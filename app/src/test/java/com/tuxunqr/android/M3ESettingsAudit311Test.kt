package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ViewfinderLogic
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 16, second leg (v1.0.311): settings centre re-check,
 * second round — the .288 spacing repairs (six blocks: three on
 * the theme page, three on the create / general pages) read back
 * line by line and still in place, the seven hub entries and the
 * six sub-pages checked item by item. Zero real problems found,
 * so production is untouched; this file pins what the JVM suite
 * can reach (changelog, the >= table guard, the three-language
 * rendering, and the second-round behaviour probes), and the
 * source-level pins (the untouched production tree, the entrance /
 * Box / AnimatedVisibility child counts, the spacedBy + Spacer
 * co-occurrences, the zero Log.* pin, the fixture yardstick, the
 * .288 fix sites themselves) live in hidden/sweep311.py and
 * hidden/i18n311_audit.py.
 *
 * Sixteenth batch (.311): >= guard (1349), non-closing version.
 */
class M3ESettingsAudit311Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog312Continuous() {
        assertEquals(312, Changelog.ENTRIES.size)
        assertEquals("1.0.311", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.311, no gaps.
        assertEquals(
            (0..311).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.310", Changelog.previous().first().version)
        assertEquals(311, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1349Keys() {
        // 1345 (v1.0.310) + 4 new v1.0.311 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Sixteenth batch (.311): >= guard (1349), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1349)
    }

    @Test
    fun entry311RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.311" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十五版：设置中心复查第二轮"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十六批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 312 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, forty-fifth version: a second re-check of the settings centre — the six v1.0.288 spacing repairs read back line by line and still in place, seven hub entries and six pages with their stagger indices complete; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: the interface-style switch keeps the same order and the same callback on both layouts, backup keys stay 25 = 18 + 7, language switching takes effect at once, the theme-page fold repair holds, and spacing is counted once; the six scan switches and five habit switches, the three viewfinder sizes, the four error-correction levels, the two start-page choices, the four language choices, the data page summary, cache clearing and history clearing, the three appearance modes and the four theme colours are all untouched.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Sixteenth batch, second leg: v1.0.311, the second settings-centre re-check, has shipped; the next leg, v1.0.312, is the fourth closing audit.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 312 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1349 keys; all 2195 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.311 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .311 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.311" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.311 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .310 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.310" }
        assertTrue(prev.sections[0].lines[3].contains("311 條"))
        assertTrue(prev.sections[0].lines[3].contains("1345 條"))
        assertTrue(prev.sections[0].lines[3].contains("2187 例"))
    }

    @Test
    fun entry311ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.311" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.311" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.311 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry310RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.310" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 311 條"))
        assertTrue(line.contains("譯表 1345 條"))
        assertTrue(line.contains("全量測試 2187 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十四版"))
        // The sixteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here: .310 is the
        // first leg (311 / 1345 / 2187), .311 is the second leg
        // (312 / 1349 / 2195), .312 is filled in by the last leg.
        val leg310 = Changelog.ENTRIES.first { it.version == "1.0.310" }
        assertTrue(leg310.sections[0].lines[3].contains("311 條"))
        assertTrue(leg310.sections[0].lines[3].contains("1345 條"))
        assertTrue(leg310.sections[0].lines[3].contains("2187 例"))
        val leg311 = Changelog.ENTRIES.first { it.version == "1.0.311" }
        assertTrue(leg311.sections[0].lines[3].contains("312 條"))
        assertTrue(leg311.sections[0].lines[3].contains("1349 條"))
        assertTrue(leg311.sections[0].lines[3].contains("2195 例"))
    }

    // ---------- settings centre, second-round probes ----------

    /** Every snapshot field takes a non-fallback value, so a
     * dropped field would show up as a wrong value, not as a
     * silent default (the .293 fixture-blindness lesson). */
    private fun fullSnapshot() = SettingsSnapshot(
        theme = "PINK",
        vibrateOnScan = false,
        soundOnScan = false,
        invertScan = false,
        autoCopyOnScan = true,
        autoOpenUrlOnScan = true,
        continuousAutoSave = false,
        viewfinderSize = "SMALL",
        autoTorchOnLowLight = true,
        defaultEcLevel = "H",
        keepScreenOnScan = false,
        powerSaveScan = true,
        startDestination = "SCAN",
        appearanceMode = "DARK",
        continuousDedupeOnce = true,
        autoOpenPaymentCode = true,
        language = "ENGLISH",
        uiStyle = "CLASSIC"
    )

    @Test
    fun settingsBackupKeys25Equals18Plus7() {
        // 25 keys the store knows: 18 ride the backup snapshot,
        // 7 stay local (draft, templates, permission intro state,
        // recent create types, scan session state).
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        val localKeys = setOf(
            "create_draft_json", "create_templates_json",
            "permissions_intro_done", "permissions_declined",
            "recent_create_types", "scan_continuous", "scan_front_camera"
        )
        assertTrue(SettingsStore.KNOWN_KEYS.containsAll(localKeys))
        // The snapshot carries exactly its 18 fields, no more.
        val snapshot = fullSnapshot()
        val json = snapshot.toJson()
        assertEquals(18, json.length())
        assertEquals(
            setOf(
                "theme", "vibrateOnScan", "soundOnScan", "invertScan",
                "autoCopyOnScan", "autoOpenUrlOnScan", "continuousAutoSave",
                "viewfinderSize", "autoTorchOnLowLight", "defaultEcLevel",
                "keepScreenOnScan", "powerSaveScan", "startDestination",
                "appearanceMode", "continuousDedupeOnce", "autoOpenPaymentCode",
                "language", "uiStyle"
            ),
            json.keys().asSequence().toSet()
        )
        // uiStyle is the 18th snapshot field (declaration order:
        // component18) and language the 17th.
        assertEquals("CLASSIC", snapshot.component18())
        assertEquals("ENGLISH", snapshot.component17())
        // A full round trip is exact, field by field.
        assertEquals(snapshot, SettingsSnapshot.fromJson(json))
        // An old backup without uiStyle / language falls back to
        // the defaults (new M3E home page, follow the system) and
        // keeps the other sixteen fields.
        val oldJson = JSONObject()
        oldJson.put("theme", "PINK")
        oldJson.put("vibrateOnScan", false)
        oldJson.put("soundOnScan", false)
        oldJson.put("invertScan", false)
        oldJson.put("autoCopyOnScan", true)
        oldJson.put("autoOpenUrlOnScan", true)
        oldJson.put("continuousAutoSave", false)
        oldJson.put("viewfinderSize", "SMALL")
        oldJson.put("autoTorchOnLowLight", true)
        oldJson.put("defaultEcLevel", "H")
        oldJson.put("keepScreenOnScan", false)
        oldJson.put("powerSaveScan", true)
        oldJson.put("startDestination", "SCAN")
        oldJson.put("appearanceMode", "DARK")
        oldJson.put("continuousDedupeOnce", true)
        oldJson.put("autoOpenPaymentCode", true)
        val restored = SettingsSnapshot.fromJson(oldJson)
        assertNotNull(restored)
        assertEquals("EXPRESSIVE", restored!!.uiStyle)
        assertEquals("SYSTEM", restored.language)
        assertEquals("PINK", restored.theme)
        assertEquals("SMALL", restored.viewfinderSize)
        // The whole full-backup document round-trips too.
        val entries = listOf(HistoryEntry(1, HistoryEntry.KIND_SCAN, "hello", "QR_CODE", 1))
        val templates = listOf(CreateTemplate(1, "t1", CreateDraft(text = "x1")))
        val doc = FullBackup.toBackupJson(entries, snapshot, templates, 123L)
        val parsed = FullBackup.parseBackup(doc)
        assertTrue(parsed is FullBackup.ParseResult.Ok)
        val ok = parsed as FullBackup.ParseResult.Ok
        assertEquals(snapshot, ok.settings)
        assertEquals(templates, ok.templates)
        assertEquals(1, ok.entries.size)
    }

    @Test
    fun settingsSecondRoundProbes() {
        // --- Language: four stored modes, unknown means SYSTEM;
        // SYSTEM follows the system locale (outside the three,
        // English; a bare zh is Traditional).
        assertEquals(
            listOf("SYSTEM", "SIMPLIFIED", "TRADITIONAL", "ENGLISH"),
            LanguageLogic.MODES
        )
        assertEquals("SYSTEM", LanguageLogic.normalize(null))
        assertEquals("SYSTEM", LanguageLogic.normalize("BOGUS"))
        assertEquals("ENGLISH", LanguageLogic.normalize("ENGLISH"))
        assertEquals("SIMPLIFIED", LanguageLogic.resolve("SIMPLIFIED", Locale.ENGLISH))
        assertEquals("SIMPLIFIED", LanguageLogic.resolve("SYSTEM", Locale("zh", "CN")))
        assertEquals("TRADITIONAL", LanguageLogic.resolve("SYSTEM", Locale("zh", "TW")))
        assertEquals("TRADITIONAL", LanguageLogic.resolve("SYSTEM", Locale("zh", "HK")))
        assertEquals("TRADITIONAL", LanguageLogic.resolve("SYSTEM", Locale("zh")))
        assertEquals("ENGLISH", LanguageLogic.resolve("SYSTEM", Locale.ENGLISH))
        assertEquals("ENGLISH", LanguageLogic.resolve("SYSTEM", Locale.FRENCH))
        assertEquals("ENGLISH", LanguageLogic.resolve("SYSTEM", null))
        // --- Interface style: unknown means the new M3E page.
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize(null))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("BOGUS"))
        assertEquals(UiStyle.CLASSIC, UiStyle.normalize("CLASSIC"))
        assertEquals(UiStyle.EXPRESSIVE, UiStyle.normalize("EXPRESSIVE"))
        assertEquals(listOf(UiStyle.CLASSIC, UiStyle.EXPRESSIVE), UiStyle.MODES)
        // --- Appearance: three modes, unknown means SYSTEM.
        assertEquals(listOf("SYSTEM", "LIGHT", "DARK"), AppearanceLogic.MODES)
        assertEquals("SYSTEM", AppearanceLogic.normalize("BOGUS"))
        assertTrue(AppearanceLogic.isDark("DARK", false))
        assertFalse(AppearanceLogic.isDark("LIGHT", true))
        assertTrue(AppearanceLogic.isDark("SYSTEM", true))
        assertFalse(AppearanceLogic.isDark("SYSTEM", false))
        // --- Viewfinder: three steps, smallest first; unknown
        // falls back to MEDIUM (264dp).
        assertEquals(listOf("SMALL", "MEDIUM", "LARGE"), ViewfinderLogic.STEPS)
        assertEquals(200, ViewfinderLogic.dpFor("SMALL"))
        assertEquals(264, ViewfinderLogic.dpFor("MEDIUM"))
        assertEquals(320, ViewfinderLogic.dpFor("LARGE"))
        assertEquals(264, ViewfinderLogic.dpFor("BOGUS"))
        assertEquals("MEDIUM", ViewfinderLogic.normalize("BOGUS"))
        assertEquals("小", ViewfinderLogic.label("SMALL", simp))
        // --- Settings copy: every hub title, switch title,
        // language choice, theme-group title and radio label is
        // a real table key with three non-blank renderings.
        val settingsKeys = listOf(
            "設置", "掃描", "製作", "通用", "外觀", "數據", "權限", "關於",
            "掃描成功震動", "掃描成功提示音", "反色碼識別",
            "暗光自動開手電筒", "掃描時保持屏幕常亮", "節能掃描",
            "掃到自動複製", "掃到網址自動打開", "掃到支付碼自動打開",
            "連續模式自動保存", "同一條碼只記一次",
            "跟隨系統", "簡體中文", "繁體中文", "English",
            "外觀模式", "界面風格", "主題色", "最新 M3E", "經典 UI",
            "取景框大小", "預設糾錯等級", "打開 App 時", "語言"
        )
        // Language names are shown in their own script in every
        // language — the picker convention, not a leak: 簡體中文
        // renders as 简体中文, 繁體中文 as 繁體中文, so the two
        // names are exempt from the English-is-CJK-free check.
        val ownScriptNames = mapOf("簡體中文" to "简体中文", "繁體中文" to "繁體中文")
        for (key in settingsKeys) {
            assertTrue("settings key missing from table: $key", key in AppStrings.TABLE)
            assertEquals(key, tr(key, trad))
            assertTrue("blank simplified for $key", tr(key, simp).isNotBlank())
            assertTrue("blank English for $key", tr(key, en).isNotBlank())
            if (key in ownScriptNames) {
                assertEquals(ownScriptNames.getValue(key), tr(key, en))
            } else {
                assertFalse(
                    "English rendering carries CJK for $key",
                    tr(key, en).any { it in '\u4e00'..'\u9fff' }
                )
            }
        }
        assertEquals("掃描成功震動", tr("掃描成功震動", trad))
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
    }

    // ---------- i18n: three renderings + missing-key fallback ----------

    @Test
    fun missingKeyFallsBackToTraditional() {
        // Every key in the table must carry three non-blank
        // renderings: a blank simplified or English string
        // would show an empty label in that language.
        for ((traditional, pair) in AppStrings.TABLE) {
            assertTrue("blank traditional key", traditional.isNotBlank())
            assertTrue("blank simplified for $traditional", pair.first.isNotBlank())
            assertTrue("blank English for $traditional", pair.second.isNotBlank())
        }
        // A missing key falls back to the traditional text
        // itself, in all three languages — never blank, never
        // a crash, never a raw key shown as an empty string.
        val missing = "不存在的鍵"
        assertEquals(missing, tr(missing, trad))
        assertEquals(missing, tr(missing, simp))
        assertEquals(missing, tr(missing, en))
        // And the fallback only fires for missing keys: a real
        // key still returns its mapped rendering.
        assertEquals("扫描成功震动", tr("掃描成功震動", simp))
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
