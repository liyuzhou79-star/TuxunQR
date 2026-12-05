package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
import org.json.JSONArray
import org.json.JSONObject

/**
 * The settings that travel in a full backup: theme plus the scan /
 * create preferences. Permission state and the create draft stay
 * out on purpose — permissions belong to the device that was asked,
 * and a half-typed draft is not worth moving.
 */
data class SettingsSnapshot(
    val theme: String?,
    val vibrateOnScan: Boolean,
    val soundOnScan: Boolean,
    val invertScan: Boolean,
    val autoCopyOnScan: Boolean,
    val autoOpenUrlOnScan: Boolean,
    val continuousAutoSave: Boolean,
    val viewfinderSize: String,
    val autoTorchOnLowLight: Boolean,
    val defaultEcLevel: String,
    /** Added in v1.0.18; defaults keep older constructions working. */
    val keepScreenOnScan: Boolean = true,
    /** Added in v1.0.38; same legacy-safe treatment. */
    val powerSaveScan: Boolean = false,
    /** Added in v1.0.65; raw stored value, see StartDestinationLogic. */
    val startDestination: String = "HOME",
    /** Added in v1.0.67; raw stored value, see AppearanceLogic. */
    val appearanceMode: String = "SYSTEM",
    /** Added in v1.0.75; see ScanDedupGate. */
    val continuousDedupeOnce: Boolean = false,
    /** Added in v1.0.105; see PaymentCodeLogic. */
    val autoOpenPaymentCode: Boolean = false,
    /** Added in v1.0.203; raw stored value, see LanguageLogic. */
    val language: String = "SYSTEM",
    /** Added in v1.0.266; raw stored value, see UiStyleLogic. */
    val uiStyle: String = "EXPRESSIVE"
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("theme", theme ?: JSONObject.NULL)
        put("vibrateOnScan", vibrateOnScan)
        put("soundOnScan", soundOnScan)
        put("invertScan", invertScan)
        put("autoCopyOnScan", autoCopyOnScan)
        put("autoOpenUrlOnScan", autoOpenUrlOnScan)
        put("continuousAutoSave", continuousAutoSave)
        put("viewfinderSize", viewfinderSize)
        put("autoTorchOnLowLight", autoTorchOnLowLight)
        put("defaultEcLevel", defaultEcLevel)
        put("keepScreenOnScan", keepScreenOnScan)
        put("powerSaveScan", powerSaveScan)
        put("startDestination", startDestination)
        put("appearanceMode", appearanceMode)
        put("continuousDedupeOnce", continuousDedupeOnce)
        put("autoOpenPaymentCode", autoOpenPaymentCode)
        put("language", language)
        put("uiStyle", uiStyle)
    }

    companion object {
        private val BOOLEAN_KEYS = listOf(
            "vibrateOnScan", "soundOnScan", "invertScan", "autoCopyOnScan",
            "autoOpenUrlOnScan", "continuousAutoSave", "autoTorchOnLowLight"
        )

        /**
         * Parse one settings block; null when the block is broken
         * (missing keys, an unknown theme name) so the restore can
         * skip settings entirely instead of applying half of them.
         */
        fun fromJson(obj: JSONObject): SettingsSnapshot? {
            for (key in BOOLEAN_KEYS) {
                // Presence is not enough: a corrupted backup can
                // hold the right key with the wrong TYPE (a string
                // where a boolean belongs), and getBoolean below
                // would THROW on it — escaping parseBackup and
                // crashing the whole restore instead of skipping
                // the settings block as documented (found by the
                // v1.0.162 one-byte corruption sweep).
                if (obj.opt(key) !is Boolean) return null
            }
            if (!obj.has("viewfinderSize") || !obj.has("defaultEcLevel")) {
                return null
            }
            val theme: String? = when {
                obj.isNull("theme") -> null
                else -> obj.optString("theme").takeIf { name ->
                    ThemeChoice.entries.any { it.name == name }
                } ?: return null
            }
            return SettingsSnapshot(
                theme = theme,
                vibrateOnScan = obj.getBoolean("vibrateOnScan"),
                soundOnScan = obj.getBoolean("soundOnScan"),
                invertScan = obj.getBoolean("invertScan"),
                autoCopyOnScan = obj.getBoolean("autoCopyOnScan"),
                autoOpenUrlOnScan = obj.getBoolean("autoOpenUrlOnScan"),
                continuousAutoSave = obj.getBoolean("continuousAutoSave"),
                viewfinderSize = obj.optString("viewfinderSize", "MEDIUM"),
                autoTorchOnLowLight = obj.getBoolean("autoTorchOnLowLight"),
                defaultEcLevel = obj.optString("defaultEcLevel", "M"),
                // Backups written before v1.0.18 have no such key:
                // fall back to the setting's own default instead of
                // dropping the whole settings block.
                keepScreenOnScan = obj.optBoolean("keepScreenOnScan", true),
                // Backups written before v1.0.38 have no such key:
                // fall back to the setting's own default (off).
                powerSaveScan = obj.optBoolean("powerSaveScan", false),
                // Backups written before v1.0.65 have no such key:
                // fall back to the setting's own default (home).
                startDestination = obj.optString("startDestination", "HOME"),
                // Backups written before v1.0.67 have no such key:
                // fall back to the setting's own default (system).
                appearanceMode = obj.optString("appearanceMode", "SYSTEM"),
                // Backups written before v1.0.75 have no such key:
                // fall back to the setting's own default (off).
                continuousDedupeOnce = obj.optBoolean("continuousDedupeOnce", false),
                // Backups written before v1.0.105 have no such key:
                // fall back to the setting's own default (off).
                autoOpenPaymentCode = obj.optBoolean("autoOpenPaymentCode", false),
                // Backups written before v1.0.203 have no such key:
                // fall back to the setting's own default (system).
                language = obj.optString("language", "SYSTEM"),
                // Backups written before v1.0.266 have no such key:
                // fall back to the setting's own default (new M3E
                // home page). Unknown values stay raw here and are
                // normalised by UiStyleLogic at every read site.
                uiStyle = obj.optString("uiStyle", "EXPRESSIVE")
            )
        }
    }
}

/**
 * Full backup / restore (format v2): history entries plus a
 * settings snapshot plus the saved create templates, in one JSON
 * document. Reading stays compatible with the v1 history-only
 * backups from v1.0.3 — those restore their entries and leave
 * settings and templates untouched. Pure and unit-testable; the
 * UI only moves text to and from the picked document.
 */
object FullBackup {

    const val APP_TAG = "tuxunqr"
    const val KIND_TAG = "full-backup"
    const val VERSION = 2

    fun toBackupJson(
        entries: List<HistoryEntry>,
        settings: SettingsSnapshot,
        templates: List<CreateTemplate>,
        exportedAtMs: Long
    ): String {
        val root = JSONObject()
        root.put("app", APP_TAG)
        root.put("kind", KIND_TAG)
        root.put("version", VERSION)
        root.put("exportedAt", exportedAtMs)
        val array = JSONArray()
        entries.forEach { array.put(it.toJson()) }
        root.put("entries", array)
        root.put("settings", settings.toJson())
        root.put("templates", JSONArray(CreateTemplates.listToJson(templates)))
        return root.toString()
    }

    sealed interface ParseResult {
        data class Ok(
            val entries: List<HistoryEntry>,
            val skipped: Int,
            val settings: SettingsSnapshot?,
            val templates: List<CreateTemplate>?
        ) : ParseResult

        data class Error(val message: String) : ParseResult
    }

    fun parseBackup(
        text: String,
        language: String = LanguageLogic.TRADITIONAL
    ): ParseResult {
        if (text.length > HistoryBackup.MAX_FILE_CHARS) {
            return ParseResult.Error(tr("這個文件太大了，不像一份備份", language))
        }
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            return ParseResult.Error(tr("這個文件不是 TuxunQR 的備份", language))
        }
        if (root.optString("app") != APP_TAG) {
            return ParseResult.Error(tr("這個文件不是 TuxunQR 的備份", language))
        }
        return when (val kind = root.optString("kind")) {
            // v1 history-only backups restore entries and nothing else.
            HistoryBackup.KIND_TAG ->
                when (val v1 = HistoryBackup.parseBackup(text, language)) {
                    is HistoryBackup.ParseResult.Error ->
                        ParseResult.Error(v1.message)
                    is HistoryBackup.ParseResult.Ok ->
                        ParseResult.Ok(v1.entries, v1.skipped, null, null)
                }
            KIND_TAG -> parseFull(root, language)
            else -> ParseResult.Error(tr("這個文件不是 TuxunQR 的備份", language))
        }
    }

    private fun parseFull(
        root: JSONObject,
        language: String = LanguageLogic.TRADITIONAL
    ): ParseResult {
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
            val key = entry.kind + "|" + entry.timestamp + "|" + entry.content
            if (!seen.add(key)) {
                skipped++
                continue
            }
            entries.add(entry)
        }
        // A broken settings block skips settings only, never the
        // whole restore; same for templates (bad rows drop out in
        // CreateTemplates already).
        val settings = root.optJSONObject("settings")?.let {
            SettingsSnapshot.fromJson(it)
        }
        val templates = root.optJSONArray("templates")?.let {
            CreateTemplates.listFromJson(it.toString())
        }
        return ParseResult.Ok(entries, skipped, settings, templates)
    }

    /**
     * Merge restored templates into the existing ones: existing
     * order is kept, imported templates whose name and content are
     * already there are not duplicated, the rest append in file
     * order, and the combined list stays capped. Returns the merged
     * list and how many templates were actually added.
     */
    fun mergeTemplates(
        existing: List<CreateTemplate>,
        imported: List<CreateTemplate>
    ): Pair<List<CreateTemplate>, Int> {
        fun key(template: CreateTemplate): String =
            template.name + "\n" + template.draft.toJson()
        val seen = existing.mapTo(HashSet()) { key(it) }
        val merged = existing.toMutableList()
        var added = 0
        for (template in imported) {
            if (merged.size >= CreateTemplates.MAX_TEMPLATES) break
            if (!seen.add(key(template))) continue
            merged.add(template)
            added++
        }
        return merged to added
    }
}
