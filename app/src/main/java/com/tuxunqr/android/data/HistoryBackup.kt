package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
import org.json.JSONObject

/**
 * History backup / restore. The backup file is one JSON document
 * with a marker header plus the entries in the exact shape
 * [HistoryEntry] already uses, so old backups stay readable.
 * Everything here is pure and unit-testable; the UI only moves the
 * text to and from the document the user picked (no new permission).
 */
object HistoryBackup {

    const val APP_TAG = "tuxunqr"
    const val KIND_TAG = "history-backup"
    const val VERSION = 1

    /** Refuse absurd files before spending memory on parsing them. */
    const val MAX_FILE_CHARS = 5_000_000

    fun toBackupJson(entries: List<HistoryEntry>, exportedAtMs: Long): String {
        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("kind", KIND_TAG)
        root.put("version", VERSION)
        root.put("exportedAt", exportedAtMs)
        val array = org.json.JSONArray()
        entries.forEach { array.put(it.toJson()) }
        root.put("entries", array)
        return root.toString()
    }

    sealed interface ParseResult {
        data class Ok(val entries: List<HistoryEntry>, val skipped: Int) : ParseResult
        data class Error(val message: String) : ParseResult
    }

    /**
     * Parse a backup document. A file that is not a TuxunQR history
     * backup is an error; individual broken entries are skipped and
     * counted instead of failing the whole restore.
     */
    fun parseBackup(
        text: String,
        language: String = LanguageLogic.TRADITIONAL
    ): ParseResult {
        if (text.length > MAX_FILE_CHARS) {
            return ParseResult.Error(tr("這個文件太大了，不像一份歷史備份", language))
        }
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            return ParseResult.Error(tr("這個文件不是 TuxunQR 的歷史備份", language))
        }
        if (root.optString("app") != APP_TAG || root.optString("kind") != KIND_TAG) {
            return ParseResult.Error(tr("這個文件不是 TuxunQR 的歷史備份", language))
        }
        if (root.optInt("version", VERSION) > VERSION) {
            return ParseResult.Error(tr("這份備份來自更新的版本，請先升級 App 再恢復", language))
        }
        val array = root.optJSONArray("entries")
            ?: return ParseResult.Error(tr("備份裡沒有歷史記錄", language))
        val entries = mutableListOf<HistoryEntry>()
        var skipped = 0
        val seen = HashSet<String>()
        for (i in 0 until array.length()) {
            val entry = try {
                HistoryEntry.fromJson(array.getJSONObject(i))
            } catch (e: Exception) {
                skipped++
                continue
            }
            if (entry.content.isBlank()) {
                skipped++
                continue
            }
            // Duplicates inside one backup file count once.
            if (!seen.add(dedupeKey(entry))) {
                skipped++
                continue
            }
            entries.add(entry)
        }
        return ParseResult.Ok(entries, skipped)
    }

    private fun dedupeKey(entry: HistoryEntry): String =
        entry.kind + "|" + entry.timestamp + "|" + entry.content

    /**
     * Merge [imported] into [existing]: entries already present
     * (same kind + content + timestamp) are not duplicated; imported
     * ids that collide with a different existing entry are reassigned
     * fresh ids; the result stays newest-first and capped.
     */
    fun merge(existing: List<HistoryEntry>, imported: List<HistoryEntry>): List<HistoryEntry> {
        val existingKeys = existing.mapTo(HashSet()) { dedupeKey(it) }
        val usedIds = existing.mapTo(HashSet()) { it.id }
        var nextId = (existing.maxOfOrNull { it.id } ?: 0L) + 1
        val additions = mutableListOf<HistoryEntry>()
        for (entry in imported) {
            if (dedupeKey(entry) in existingKeys) continue
            var candidate = entry
            if (candidate.id in usedIds) {
                while (nextId in usedIds) nextId++
                candidate = candidate.copy(id = nextId)
                nextId++
            }
            usedIds.add(candidate.id)
            additions.add(candidate)
        }
        return (existing + additions)
            .sortedByDescending { it.timestamp }
            .take(HistoryEntry.MAX_ENTRIES)
    }
}
