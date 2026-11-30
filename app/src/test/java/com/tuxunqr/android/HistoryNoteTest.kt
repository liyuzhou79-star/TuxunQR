package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.NoteLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.51: history-entry notes — the pure normalization, the
 * one-line list shape, and the JSON storage contract (old data
 * without a note key reads back empty; note-less entries keep the
 * exact pre-note JSON shape).
 */
class HistoryNoteTest {

    @Test
    fun normalizeTrimsAndKeepsInnerLines() {
        assertEquals("公司門口的 WiFi", NoteLogic.normalize("  公司門口的 WiFi  "))
        assertEquals("第一行\n第二行", NoteLogic.normalize("\n第一行\n第二行\n"))
        assertEquals("", NoteLogic.normalize(""))
        assertEquals("", NoteLogic.normalize("   \n  "))
    }

    @Test
    fun normalizeCapsAtMaxChars() {
        val long = "a".repeat(NoteLogic.MAX_CHARS + 50)
        assertEquals(NoteLogic.MAX_CHARS, NoteLogic.normalize(long).length)
        val exact = "b".repeat(NoteLogic.MAX_CHARS)
        assertEquals(exact, NoteLogic.normalize(exact))
    }

    @Test
    fun listLineFlattensWhitespaceRuns() {
        assertEquals("第一行 第二行", NoteLogic.listLine("第一行\n第二行"))
        assertEquals("a b c", NoteLogic.listLine("  a \n\n  b\t\tc  "))
        assertEquals("", NoteLogic.listLine(" \n "))
        assertEquals("單行", NoteLogic.listLine("單行"))
    }

    @Test
    fun hasNoteFollowsBlankness() {
        assertTrue(NoteLogic.hasNote("x"))
        assertFalse(NoteLogic.hasNote(""))
        assertFalse(NoteLogic.hasNote("  "))
    }

    @Test
    fun noteRoundTripsThroughEntryJson() {
        val entry = HistoryEntry(
            7L, HistoryEntry.KIND_SCAN, "https://a.com", "QR_CODE", 7000L,
            favorite = true, note = "公司門口的 WiFi"
        )
        val restored = HistoryEntry.fromJson(entry.toJson())
        assertEquals(entry, restored)
        assertEquals("公司門口的 WiFi", restored.note)
    }

    @Test
    fun notelessEntryJsonHasNoNoteKey() {
        val entry = HistoryEntry(
            1L, HistoryEntry.KIND_CREATE, "hello", "QR_CODE", 1000L
        )
        val json = entry.toJson()
        assertFalse("note-less entries keep the old shape", json.has("note"))
        // And the whole list round-trips unchanged.
        val restored = HistoryEntry.listFromJson(HistoryEntry.listToJson(listOf(entry)))
        assertEquals(listOf(entry), restored)
        assertEquals("", restored[0].note)
    }

    @Test
    fun legacyJsonWithoutNoteDefaultsEmpty() {
        val legacy = JSONObject(
            """{"id":3,"kind":"scan","content":"x","format":"QR_CODE","timestamp":3000,"favorite":true}"""
        )
        val restored = HistoryEntry.fromJson(legacy)
        assertEquals("", restored.note)
        assertTrue(restored.favorite)
    }

    @Test
    fun blankNoteIsNotWrittenEither() {
        val entry = HistoryEntry(
            2L, HistoryEntry.KIND_SCAN, "y", null, 2000L, note = "   "
        )
        assertFalse(entry.toJson().has("note"))
    }
}
