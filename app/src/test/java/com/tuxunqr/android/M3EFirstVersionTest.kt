package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.266 — M3E first version.
 *
 * Pins the three things this version does: the Compose BOM moves
 * to 2026.11.01 (material3 1.5.0), the theme page gains an
 * "interface style" switch (Latest M3E / Classic UI, default
 * Latest M3E, in the backup), and the home page is redrawn in
 * the latest M3E behind that switch while the classic home page
 * is kept and only routed around. The UI-level pins (the switch
 * rows, the expressive home layout) live in hidden/i18n266_audit.py
 * as source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table, the style logic and the backup
 * split. The .265 / .264 / .233 nails stay at their published
 * numbers — a roll must never rewrite an old entry's own words.
 */
class M3EFirstVersionTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog267Continuous() {
        assertEquals(268, Changelog.ENTRIES.size)
        assertEquals("1.0.267", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.267, no gaps.
        assertEquals(
            (0..267).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.266", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1173Keys() {
        // 1159 (v1.0.265) + 10 new v1.0.266 keys: the five
        // interface-style strings, the "M3E" section title, and
        // the four new changelog lines. The signature line is a
        // reused key, so it adds nothing. Rolled in v1.0.267:
        // 1169 + 4 new scan-page changelog lines = 1173. This
        // batch pins the table size with >=; the exact number is
        // pinned only in the closing version (.269).
        assertTrue(AppStrings.TABLE.size >= 1173)
    }

    @Test
    fun entry266RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.266" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第一版：Compose BOM 升到 2026.11.01"))
        assertTrue(simpSections[0].lines[1].startsWith("设置 → 主题加"))
        assertTrue(simpSections[0].lines[2].startsWith("界面风格进备份"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 267 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, first version"))
        assertTrue(enSections[0].lines[1].startsWith("Settings"))
        assertTrue(enSections[0].lines[2].startsWith("The interface style"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.266 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry266ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.266" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.266" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry265RenderingNailUnchanged() {
        // The v1.0.265 nail stays at its published numbers
        // (266 / 1159 / 1864) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.265" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 266 條"))
        assertTrue(line.contains("譯表 1159 條"))
        assertTrue(line.contains("全量測試 1864 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("審計收尾：.263 的歷史與數據頁再審"))
    }

    @Test
    fun entry264RenderingNailUnchanged() {
        // The v1.0.264 nail stays at its published numbers
        // (265 / 1155 / 1852) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.264" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 265 條"))
        assertTrue(line.contains("譯表 1155 條"))
        assertTrue(line.contains("全量測試 1852 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("製作頁與加密碼再審"))
    }

    @Test
    fun entry233CountNailUnchanged() {
        val entry = Changelog.ENTRIES.first { it.version == "1.0.233" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 234 條"))
        assertTrue(line.contains("譯表 1031 條"))
        assertTrue(line.contains("全量測試 1352 例"))
    }

    @Test
    fun uiStyleNormalizeMatrix() {
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(null))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(""))
        assertEquals(UiStyle.CLASSIC, UiStyle.normalize("CLASSIC"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("EXPRESSIVE"))
        // Case differs: not an exact stored name, so the default.
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("classic"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("GARBAGE"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(" EXPRESSIVE"))
        assertEquals(UiStyle.CLASSIC, UiStyle.fromName("CLASSIC"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.fromName(null))
    }

    @Test
    fun uiStyleModesAndDefault() {
        assertEquals(listOf(UiStyle.CLASSIC, UiStyle.EXPRESSIVE), UiStyle.MODES)
        assertEquals("EXPRESSIVE", UiStyle.DEFAULT_NAME)
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(UiStyle.DEFAULT_NAME))
    }

    @Test
    fun backupKeys25Split18Plus7() {
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertTrue("ui_style" in SettingsStore.KNOWN_KEYS)
        // The 18 settings keys that travel in a full backup
        // (SettingsSnapshot fields, store spelling).
        val backupStoreKeys = setOf(
            "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
            "auto_copy_on_scan", "auto_open_url_on_scan", "continuous_auto_save",
            "default_ec_level", "viewfinder_size", "auto_torch_on_low_light",
            "keep_screen_on_scan", "power_save_scan", "start_destination",
            "appearance_mode", "continuous_dedupe_once", "auto_open_payment_code",
            "language", "ui_style"
        )
        assertEquals(18, backupStoreKeys.size)
        assertTrue(SettingsStore.KNOWN_KEYS.containsAll(backupStoreKeys))
        // The 7 keys that stay on the device, unchanged.
        assertEquals(
            setOf(
                "create_draft_json", "create_templates_json",
                "permissions_intro_done", "permissions_declined",
                "recent_create_types", "scan_continuous", "scan_front_camera"
            ),
            SettingsStore.KNOWN_KEYS - backupStoreKeys
        )
        // The snapshot itself serialises exactly those 18 keys.
        val snapshot = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M", uiStyle = "CLASSIC"
        )
        assertEquals(18, snapshot.toJson().length())
        assertTrue(snapshot.toJson().has("uiStyle"))
        assertEquals("CLASSIC", snapshot.uiStyle)
        assertEquals("SYSTEM", snapshot.language)
        // A snapshot built without the new field defaults to the
        // new home page, like an old backup without the key.
        val defaulted = SettingsSnapshot(
            theme = null, vibrateOnScan = true, soundOnScan = true,
            invertScan = false, autoCopyOnScan = false,
            autoOpenUrlOnScan = false, continuousAutoSave = true,
            viewfinderSize = "MEDIUM", autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertEquals("EXPRESSIVE", defaulted.uiStyle)
    }

    @Test
    fun snapshotRoundTripsUiStyleClassic() {
        // A CLASSIC snapshot survives a JSON round trip exactly.
        val snapshot = SettingsSnapshot(
            theme = "PURPLE", vibrateOnScan = false, soundOnScan = false,
            invertScan = false, autoCopyOnScan = true,
            autoOpenUrlOnScan = true, continuousAutoSave = false,
            viewfinderSize = "SMALL", autoTorchOnLowLight = true,
            defaultEcLevel = "H", keepScreenOnScan = false,
            powerSaveScan = true, startDestination = "SCAN",
            appearanceMode = "DARK", continuousDedupeOnce = true,
            autoOpenPaymentCode = true, language = "ENGLISH",
            uiStyle = "CLASSIC"
        )
        assertEquals(snapshot, SettingsSnapshot.fromJson(snapshot.toJson()))
        // An old backup without the uiStyle key reads back as the
        // new home page instead of dropping the settings block.
        val oldJson = JSONObject()
            .put("theme", JSONObject.NULL)
            .put("vibrateOnScan", true).put("soundOnScan", true)
            .put("invertScan", true).put("autoCopyOnScan", false)
            .put("autoOpenUrlOnScan", false).put("continuousAutoSave", true)
            .put("viewfinderSize", "MEDIUM").put("autoTorchOnLowLight", false)
            .put("defaultEcLevel", "M").put("keepScreenOnScan", true)
            .put("powerSaveScan", false).put("startDestination", "HOME")
            .put("appearanceMode", "SYSTEM").put("continuousDedupeOnce", false)
            .put("autoOpenPaymentCode", false).put("language", "SYSTEM")
        val parsed = SettingsSnapshot.fromJson(oldJson)
        assertTrue(parsed != null)
        assertEquals("EXPRESSIVE", parsed!!.uiStyle)
        assertEquals("SYSTEM", parsed.language)
        // A damaged uiStyle value survives the parse raw and is
        // normalised to the new home page at every read site.
        val damagedJson = JSONObject(oldJson.toString())
            .put("uiStyle", "GARBAGE")
        val damaged = SettingsSnapshot.fromJson(damagedJson)
        assertTrue(damaged != null)
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(damaged!!.uiStyle))
    }

    @Test
    fun guideFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    @Test
    fun uiStyleKeysAreTranslated() {
        assertEquals("界面风格", tr("界面風格", simp))
        assertEquals("Interface style", tr("界面風格", en))
        assertEquals("最新 M3E", tr("最新 M3E", simp))
        assertEquals("Latest M3E", tr("最新 M3E", en))
        assertEquals("经典 UI", tr("經典 UI", simp))
        assertEquals("Classic UI", tr("經典 UI", en))
        assertEquals("原来的首页与配色，行为不变", tr("原來的首頁與配色，行為不變", simp))
        assertEquals(
            "The original home page and colours, behaviour unchanged",
            tr("原來的首頁與配色，行為不變", en)
        )
        assertEquals(
            "新版 expressive 首页，大圆角、强调字阶与活泼动效",
            tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", simp)
        )
        assertTrue(
            tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", en)
                .startsWith("The new expressive home page")
        )
    }
}
