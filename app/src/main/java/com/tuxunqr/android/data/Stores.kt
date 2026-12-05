package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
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

    fun displayName(language: String): String = tr(label, language);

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

    /** Try inverted (white-on-black) codes too when scanning. Default on. */
    var invertScan: Boolean
        get() = prefs.getBoolean(KEY_INVERT, true)
        set(value) {
            prefs.edit().putBoolean(KEY_INVERT, value).apply()
        }

    /** Copy every scanned result to the clipboard automatically. Default off. */
    var autoCopyOnScan: Boolean
        get() = prefs.getBoolean(KEY_AUTO_COPY, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_COPY, value).apply()
        }

    /** Open scanned URLs in the browser right away. Default off. */
    var autoOpenUrlOnScan: Boolean
        get() = prefs.getBoolean(KEY_AUTO_OPEN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_OPEN, value).apply()
        }

    /**
     * Jump straight to the payment app when a fresh scan turns
     * out to be a payment collection code (v1.0.105). Default
     * off — a printed code could be anyone's, so auto-jumping to
     * a payment page stays opt-in.
     */
    var autoOpenPaymentCode: Boolean
        get() = prefs.getBoolean(KEY_AUTO_OPEN_PAYMENT, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_OPEN_PAYMENT, value).apply()
        }

    /** In continuous mode, save each scan to history immediately. Default on. */
    var continuousAutoSave: Boolean
        get() = prefs.getBoolean(KEY_CONT_AUTO_SAVE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_CONT_AUTO_SAVE, value).apply()
        }

    /**
     * In continuous mode, record each code only once per batch
     * (v1.0.75, see ScanDedupGate). Default off — off is exactly
     * the long-standing behaviour (only the 3-second anti-jitter
     * window dedupes).
     */
    var continuousDedupeOnce: Boolean
        get() = prefs.getBoolean(KEY_CONT_DEDUPE_ONCE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_CONT_DEDUPE_ONCE, value).apply()
        }

    /** Viewfinder frame size step on the scan page: SMALL/MEDIUM/LARGE. */
    var viewfinderSize: String
        get() = prefs.getString(KEY_VIEWFINDER, "MEDIUM") ?: "MEDIUM"
        set(value) {
            prefs.edit().putString(KEY_VIEWFINDER, value).apply()
        }

    /** Turn the torch on by itself when the scene is too dark. Default off. */
    var autoTorchOnLowLight: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TORCH, false)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_TORCH, value).apply()
        }

    /** Adaptive decode throttling while scanning. Default off. */
    var powerSaveScan: Boolean
        get() = prefs.getBoolean(KEY_POWER_SAVE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_POWER_SAVE, value).apply()
        }

    /** Keep the screen awake while the scan page is open. Default on. */
    var keepScreenOnScan: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) {
            prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()
        }

    /** Default QR error-correction level for the create page: L/M/Q/H. */
    var defaultEcLevel: String
        get() = prefs.getString(KEY_EC_LEVEL, "M") ?: "M"
        set(value) {
            prefs.edit().putString(KEY_EC_LEVEL, value).apply()
        }

    /**
     * Create types the user generated with most recently, most
     * recent first (see RecentCreateTypes). A device habit like
     * the draft below: deliberately not part of the backup
     * snapshot.
     */
    var recentCreateTypes: List<String>
        get() = com.tuxunqr.android.qr.RecentCreateTypes
            .parseStored(prefs.getString(KEY_RECENT_CREATE_TYPES, null))
        set(value) {
            prefs.edit()
                .putString(
                    KEY_RECENT_CREATE_TYPES,
                    com.tuxunqr.android.qr.RecentCreateTypes.toStored(value)
                )
                .apply()
        }

    /**
     * Scan-page habits remembered across visits (v1.0.64, see
     * ScanMemoryLogic): whether continuous mode was on and whether
     * the front camera was selected. The torch is never stored —
     * it starts off on every visit. Device habits, not backup
     * material (same treatment as the recent create types).
     */
    var scanContinuous: Boolean
        get() = prefs.getBoolean(KEY_SCAN_CONTINUOUS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SCAN_CONTINUOUS, value).apply()
        }

    var scanFrontCamera: Boolean
        get() = prefs.getBoolean(KEY_SCAN_FRONT_CAMERA, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SCAN_FRONT_CAMERA, value).apply()
        }

    /**
     * Where a cold start lands (v1.0.65, see
     * StartDestinationLogic): the raw stored preference; readers
     * normalise it through the logic, so anything unexpected
     * behaves as the home page.
     */
    var startDestination: String
        get() = prefs.getString(KEY_START_DESTINATION, "HOME") ?: "HOME"
        set(value) {
            prefs.edit().putString(KEY_START_DESTINATION, value).apply()
        }

    /**
     * Appearance mode (v1.0.67, see AppearanceLogic): follow the
     * system dark setting, or pin light / dark. Stored raw;
     * readers normalise, so anything unexpected behaves as
     * SYSTEM — the pre-v1.0.67 behaviour.
     */
    var appearanceMode: String
        get() = prefs.getString(KEY_APPEARANCE_MODE, "SYSTEM") ?: "SYSTEM"
        set(value) {
            prefs.edit().putString(KEY_APPEARANCE_MODE, value).apply()
        }

    /**
     * Home-page interface style (v1.0.266, see UiStyleLogic):
     * the raw stored preference; readers normalise, so anything
     * unexpected behaves as EXPRESSIVE — the new M3E home page.
     */
    var uiStyle: String
        get() = prefs.getString(KEY_UI_STYLE, "EXPRESSIVE") ?: "EXPRESSIVE"
        set(value) {
            prefs.edit().putString(KEY_UI_STYLE, value).apply()
        }

    /**
     * App language (v1.0.203, see LanguageLogic): the raw stored
     * preference; readers normalise, so anything unexpected
     * behaves as SYSTEM (follow the system language).
     */
    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "SYSTEM") ?: "SYSTEM"
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value).apply()
        }

    /** Create-page form draft JSON (see CreateDraft); null when empty. */
    var createDraftJson: String?
        get() = prefs.getString(KEY_CREATE_DRAFT, null)
        set(value) {
            prefs.edit().putString(KEY_CREATE_DRAFT, value).apply()
        }

    /** Saved create templates JSON list (see CreateTemplates). */
    var createTemplatesJson: String?
        get() = prefs.getString(KEY_CREATE_TEMPLATES, null)
        set(value) {
            prefs.edit().putString(KEY_CREATE_TEMPLATES, value).apply()
        }

    /** True once the first-launch集中 permission step has been shown. */
    var permissionsIntroDone: Boolean
        get() = prefs.getBoolean(KEY_PERMS_DONE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_PERMS_DONE, value).apply()
        }

    /** Runtime permissions the user has declined in the intro step. */
    var declinedPermissions: Set<String>
        get() = prefs.getStringSet(KEY_PERMS_DECLINED, emptySet()) ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_PERMS_DECLINED, value).apply()
        }

    /** The settings a full backup carries (see FullBackup). */
    fun snapshot(): SettingsSnapshot = SettingsSnapshot(
        theme = theme?.name,
        vibrateOnScan = vibrateOnScan,
        soundOnScan = soundOnScan,
        invertScan = invertScan,
        autoCopyOnScan = autoCopyOnScan,
        autoOpenUrlOnScan = autoOpenUrlOnScan,
        continuousAutoSave = continuousAutoSave,
        continuousDedupeOnce = continuousDedupeOnce,
        autoOpenPaymentCode = autoOpenPaymentCode,
        viewfinderSize = viewfinderSize,
        autoTorchOnLowLight = autoTorchOnLowLight,
        defaultEcLevel = defaultEcLevel,
        keepScreenOnScan = keepScreenOnScan,
        powerSaveScan = powerSaveScan,
        startDestination = startDestination,
        appearanceMode = appearanceMode,
        language = language,
        uiStyle = uiStyle
    )

    /** Apply a restored snapshot; a null theme leaves the theme alone. */
    fun applySnapshot(snapshot: SettingsSnapshot) {
        snapshot.theme?.let { theme = ThemeChoice.fromName(it) }
        vibrateOnScan = snapshot.vibrateOnScan
        soundOnScan = snapshot.soundOnScan
        invertScan = snapshot.invertScan
        autoCopyOnScan = snapshot.autoCopyOnScan
        autoOpenUrlOnScan = snapshot.autoOpenUrlOnScan
        continuousAutoSave = snapshot.continuousAutoSave
        continuousDedupeOnce = snapshot.continuousDedupeOnce
        autoOpenPaymentCode = snapshot.autoOpenPaymentCode
        viewfinderSize = snapshot.viewfinderSize
        autoTorchOnLowLight = snapshot.autoTorchOnLowLight
        defaultEcLevel = snapshot.defaultEcLevel
        keepScreenOnScan = snapshot.keepScreenOnScan
        powerSaveScan = snapshot.powerSaveScan
        startDestination = snapshot.startDestination
        appearanceMode = snapshot.appearanceMode
        language = snapshot.language
        uiStyle = UiStyle.normalize(snapshot.uiStyle).name
    }

    companion object {
        /**
         * Every preference key this store uses, spelled by the
         * constants themselves (v1.0.41 audit). Renaming any key
         * would orphan the settings stored under the old name on
         * every upgraded install, so the drill test pins this set
         * word for word — a rename turns the test red first.
         */
        val KNOWN_KEYS: Set<String> = setOf(
            KEY_THEME, KEY_VIBRATE, KEY_SOUND, KEY_INVERT,
            KEY_AUTO_COPY, KEY_AUTO_OPEN, KEY_CONT_AUTO_SAVE,
            KEY_EC_LEVEL, KEY_VIEWFINDER, KEY_AUTO_TORCH,
            KEY_KEEP_SCREEN_ON, KEY_POWER_SAVE, KEY_CREATE_DRAFT,
            KEY_CREATE_TEMPLATES, KEY_PERMS_DONE, KEY_PERMS_DECLINED,
            KEY_RECENT_CREATE_TYPES, KEY_SCAN_CONTINUOUS,
            KEY_SCAN_FRONT_CAMERA, KEY_START_DESTINATION,
            KEY_APPEARANCE_MODE, KEY_CONT_DEDUPE_ONCE,
            KEY_AUTO_OPEN_PAYMENT, KEY_LANGUAGE, KEY_UI_STYLE
        )

        const val KEY_THEME = "theme"
        const val KEY_VIBRATE = "vibrate_on_scan"
        const val KEY_SOUND = "sound_on_scan"
        const val KEY_INVERT = "invert_scan"
        const val KEY_AUTO_COPY = "auto_copy_on_scan"
        const val KEY_AUTO_OPEN = "auto_open_url_on_scan"
        const val KEY_CONT_AUTO_SAVE = "continuous_auto_save"
        const val KEY_EC_LEVEL = "default_ec_level"
        const val KEY_VIEWFINDER = "viewfinder_size"
        const val KEY_AUTO_TORCH = "auto_torch_on_low_light"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on_scan"
        const val KEY_POWER_SAVE = "power_save_scan"
        const val KEY_CREATE_DRAFT = "create_draft_json"
        const val KEY_CREATE_TEMPLATES = "create_templates_json"
        const val KEY_PERMS_DONE = "permissions_intro_done"
        const val KEY_PERMS_DECLINED = "permissions_declined"
        const val KEY_RECENT_CREATE_TYPES = "recent_create_types"
        const val KEY_SCAN_CONTINUOUS = "scan_continuous"
        const val KEY_SCAN_FRONT_CAMERA = "scan_front_camera"
        const val KEY_START_DESTINATION = "start_destination"
        const val KEY_APPEARANCE_MODE = "appearance_mode"
        const val KEY_CONT_DEDUPE_ONCE = "continuous_dedupe_once"
        const val KEY_AUTO_OPEN_PAYMENT = "auto_open_payment_code"
        const val KEY_LANGUAGE = "language"
        const val KEY_UI_STYLE = "ui_style"
    }
}

/** One history row: a scan or a creation, newest first in the store. */
data class HistoryEntry(
    val id: Long,
    val kind: String, // "scan" or "create"
    val content: String,
    val format: String?,
    val timestamp: Long,
    val favorite: Boolean = false,
    /**
     * The user's own one-line reminder about this entry (v1.0.51).
     * Only written to JSON when non-blank, so note-less entries
     * keep the exact pre-v1.0.51 shape; a missing key reads back
     * as "" for old data and old backups.
     */
    val note: String = "",
    /**
     * Pinned to the top of the history list (v1.0.81). Same
     * storage shape as [note]: only written to JSON when true,
     * so unpinned entries keep the exact pre-v1.0.81 shape; a
     * missing key reads back as false for old data and backups.
     */
    val pinned: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("kind", kind)
        put("content", content)
        put("format", format ?: JSONObject.NULL)
        put("timestamp", timestamp)
        put("favorite", favorite)
        if (note.isNotBlank()) put("note", note)
        if (pinned) put("pinned", true)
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
            timestamp = obj.optLong("timestamp"),
            favorite = obj.optBoolean("favorite", false),
            note = obj.optString("note", ""),
            pinned = obj.optBoolean("pinned", false)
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
        try {
            if (file.exists()) HistoryEntry.listFromJson(file.readText()) else emptyList()
        } catch (e: Exception) {
            // A damaged or unreadable history file must not crash
            // the app; starting empty beats not starting at all.
            emptyList()
        }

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

    /** Add a whole batch at once (continuous-scan finish), newest first. */
    fun addAll(entries: List<HistoryEntry>): List<HistoryEntry> {
        if (entries.isEmpty()) return load()
        val updated = (entries.sortedByDescending { it.timestamp } + load())
            .take(HistoryEntry.MAX_ENTRIES)
        save(updated)
        return updated
    }

    /** Merge restored backup entries into the stored history. */
    fun importMerged(imported: List<HistoryEntry>): List<HistoryEntry> {
        val merged = HistoryBackup.merge(load(), imported)
        save(merged)
        return merged
    }

    /** Remove several entries at once (multi-select batch delete). */
    fun removeMany(ids: Set<Long>): List<HistoryEntry> {
        if (ids.isEmpty()) return load()
        val updated = load().filterNot { it.id in ids }
        save(updated)
        return updated
    }

    /** Set the favourite flag on several entries at once. */
    fun setFavoriteMany(ids: Set<Long>, favorite: Boolean): List<HistoryEntry> {
        if (ids.isEmpty()) return load()
        val updated = load().map {
            if (it.id in ids) it.copy(favorite = favorite) else it
        }
        save(updated)
        return updated
    }

    fun toggleFavorite(id: Long): List<HistoryEntry> {
        val updated = load().map {
            if (it.id == id) it.copy(favorite = !it.favorite) else it
        }
        save(updated)
        return updated
    }

    /** Set (or clear, with a blank value) one entry's note. */
    fun setNote(id: Long, note: String): List<HistoryEntry> {
        val updated = load().map {
            if (it.id == id) it.copy(note = note) else it
        }
        save(updated)
        return updated
    }

    /** Pin (or unpin) one entry; the store order itself never changes. */
    fun setPinned(id: Long, pinned: Boolean): List<HistoryEntry> {
        val updated = load().map {
            if (it.id == id) it.copy(pinned = pinned) else it
        }
        save(updated)
        return updated
    }

    /**
     * Pin (or unpin) several entries at once (multi-select,
     * v1.0.97): the batch counterpart of [setPinned], shaped
     * exactly like [setFavoriteMany] — one load/save round-trip
     * through the shared [HistoryLogic.withPinned] transform, so
     * the pinned flag is only ever written inside this store.
     */
    fun setPinnedMany(ids: Set<Long>, pinned: Boolean): List<HistoryEntry> {
        if (ids.isEmpty()) return load()
        val updated = HistoryLogic.withPinned(load(), ids, pinned)
        save(updated)
        return updated
    }

    fun clear() {
        save(emptyList())
    }

    /** Size of the history file on disk (0 when absent/unreadable). */
    fun fileSizeBytes(): Long =
        try {
            if (file.exists()) file.length() else 0L
        } catch (e: Exception) {
            0L
        }

    private fun save(entries: List<HistoryEntry>) {
        try {
            file.writeText(HistoryEntry.listToJson(entries))
        } catch (e: Exception) {
            // A failed write (full storage, transient IO) must not
            // crash the caller; the in-memory list stays correct
            // and the next change retries the write.
        }
    }
}
