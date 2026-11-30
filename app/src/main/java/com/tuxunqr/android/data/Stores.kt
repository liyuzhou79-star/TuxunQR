package com.tuxunqr.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** The four user-selectable colour themes. PURPLE is the default. */
enum class ThemeChoice(val label: String) {
    MONO("黑白"),
    PURPLE("紫色"),
    PINK("粉色"),
    BLUE("藍色");

    companion object {
        fun fromName(name: String?): ThemeChoice =
            entries.firstOrNull { it.name == name } ?: PURPLE
    }
}

/** Small SharedPreferences-backed settings store. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("tuxunqr_settings", Context.MODE_PRIVATE)

    /** Null until the first-launch theme preselect has been completed. */
    var theme: ThemeChoice?
        get() = prefs.getString(KEY_THEME, null)?.let { ThemeChoice.fromName(it) }
        set(value) {
            prefs.edit().putString(KEY_THEME, value?.name).apply()
        }

    var vibrateOnScan: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_VIBRATE, value).apply()
        }

    var soundOnScan: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SOUND, value).apply()
        }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_VIBRATE = "vibrate_on_scan"
        const val KEY_SOUND = "sound_on_scan"
    }
}

/** One history row: a scan or a creation, newest first in the store. */
data class HistoryEntry(
    val id: Long,
    val kind: String, // "scan" or "create"
    val content: String,
    val format: String?,
    val timestamp: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("kind", kind)
        put("content", content)
        put("format", format ?: JSONObject.NULL)
        put("timestamp", timestamp)
    }

    companion object {
        const val KIND_SCAN = "scan"
        const val KIND_CREATE = "create"
        const val MAX_ENTRIES = 500

        fun fromJson(obj: JSONObject): HistoryEntry = HistoryEntry(
            id = obj.optLong("id"),
            kind = obj.optString("kind", KIND_SCAN),
            content = obj.optString("content", ""),
            format = if (obj.isNull("format")) null else obj.optString("format"),
            timestamp = obj.optLong("timestamp")
        )

        fun listToJson(entries: List<HistoryEntry>): String {
            val array = JSONArray()
            entries.forEach { array.put(it.toJson()) }
            return array.toString()
        }

        fun listFromJson(text: String): List<HistoryEntry> {
            if (text.isBlank()) return emptyList()
            return try {
                val array = JSONArray(text)
                (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}

/** JSON-file-backed history store (filesDir/history.json). */
class HistoryStore(context: Context) {

    private val file = File(context.filesDir, "history.json")

    fun load(): List<HistoryEntry> =
        if (file.exists()) HistoryEntry.listFromJson(file.readText()) else emptyList()

    fun add(entry: HistoryEntry): List<HistoryEntry> {
        val updated = (listOf(entry) + load()).take(HistoryEntry.MAX_ENTRIES)
        save(updated)
        return updated
    }

    fun remove(id: Long): List<HistoryEntry> {
        val updated = load().filterNot { it.id == id }
        save(updated)
        return updated
    }

    fun clear() {
        save(emptyList())
    }

    private fun save(entries: List<HistoryEntry>) {
        file.writeText(HistoryEntry.listToJson(entries))
    }
}
