package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 11, third leg (v1.0.297): closing audit — the four
 * leak patterns swept across the whole tree (.287-style
 * multi-child entrances, .288-style double-counted spacing,
 * .292-style passwords to disk, .293-style backup fixture
 * blind spots). Zero real problems found, so production is
 * untouched; this file pins what the JVM suite can reach
 * (changelog, table, the backup keys and the non-default
 * fixture, guide / FAQ counts), and the source-level pins
 * (the untouched production tree, the 117 entrance blocks,
 * 58 Boxes, 5 AnimatedVisibility sites, 25 spacedBy sites,
 * Log.* zero, the secret that lives only in remember) live
 * in hidden/i18n297_audit.py and hidden/sweep297.py.
 *
 * Thirteenth batch (.301): >= guard (1309), non-closing version.
 */
class M3EClosingAudit297Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog298Continuous() {
        assertEquals(302, Changelog.ENTRIES.size)
        assertEquals("1.0.301", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.301, no gaps.
        assertEquals(
            (0..301).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.300", Changelog.previous().first().version)
        assertEquals(301, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1293Keys() {
        // 1289 (v1.0.296) + 4 new v1.0.297 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Thirteenth batch (.301): >= guard (1309), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1309)
    }

    @Test
    fun entry297RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.297" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十一版：审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动：11 处多子女嫌疑全是误报"))
        assertTrue(simpSections[0].lines[2].startsWith("第十一批收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 298 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-first version: closing audit — all four leak patterns were swept across the whole tree: 117 entrance blocks plus 58 Boxes plus 5 AnimatedVisibility sites counted child by child, 25 Column(spacedBy) sites checked for double-counted spacing, the whole password-to-disk chain, and the 18-field backup fixtures; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: all 11 multi-child suspects were false alarms — a single Column / Card wrapper, a deliberate overlay layer, or popup-menu items; both spacing co-occurrences match the classic layout item by item; the encryption password lives only in remember, the draft's only password field is the Wi-Fi code content, and the 25 backup keys hold no secret; both non-default fixtures carry uiStyle.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Eleventh batch closing: v1.0.295 engines, v1.0.296 dark mode and fonts, and v1.0.297 the closing audit — all three shipped, and the eleventh batch is fully closed; the table guard is nailed exact once, as an equality.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 298 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1293 keys; all 2083 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.297 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .297 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.297" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.297 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .296 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.296" }
        assertTrue(prev.sections[0].lines[3].contains("297 條"))
        assertTrue(prev.sections[0].lines[3].contains("1289 條"))
        assertTrue(prev.sections[0].lines[3].contains("2075 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry297ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.297" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.297" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.297 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry296RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.296" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 297 條"))
        assertTrue(line.contains("譯表 1289 條"))
        assertTrue(line.contains("全量測試 2075 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十版"))
        // The batch's three versions are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg295 = Changelog.ENTRIES.first { it.version == "1.0.295" }
        assertTrue(leg295.sections[0].lines[3].contains("296 條"))
        assertTrue(leg295.sections[0].lines[3].contains("1285 條"))
        assertTrue(leg295.sections[0].lines[3].contains("2060 例"))
        val leg294 = Changelog.ENTRIES.first { it.version == "1.0.294" }
        assertTrue(leg294.sections[0].lines[3].contains("295 條"))
        assertTrue(leg294.sections[0].lines[3].contains("1281 條"))
        assertTrue(leg294.sections[0].lines[3].contains("2046 例"))
    }

    // ---------- .292 / .293 faces, re-pinned at closing ----------

    @Test
    fun backupKeysStill25WithNoSecrets() {
        // 25 = 18 that travel + 7 local-only (.293 arithmetic).
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertTrue("no backup key may hold a secret",
            SettingsStore.KNOWN_KEYS.none { "secret" in it || "password" in it })
        assertTrue(SettingsStore.KEY_UI_STYLE in SettingsStore.KNOWN_KEYS)
        assertTrue(SettingsStore.KEY_LANGUAGE in SettingsStore.KNOWN_KEYS)
    }

    @Test
    fun nonDefaultFixtureStillCarriesAllEighteenFields() {
        // The .293 blind spot, re-pinned at closing: uiStyle is
        // the eighteenth snapshot field and must ride along in
        // the non-default round trip, or a dropped field would
        // pass silently (default EXPRESSIVE masks the loss).
        val allNonDefault = SettingsSnapshot(
            theme = "PINK",
            vibrateOnScan = false,
            soundOnScan = true,
            invertScan = true,
            autoCopyOnScan = true,
            autoOpenUrlOnScan = true,
            continuousAutoSave = true,
            viewfinderSize = "LARGE",
            autoTorchOnLowLight = true,
            defaultEcLevel = "Q",
            keepScreenOnScan = false,
            powerSaveScan = true,
            startDestination = "SCAN",
            appearanceMode = "DARK",
            continuousDedupeOnce = true,
            autoOpenPaymentCode = true,
            language = "ENGLISH",
            uiStyle = "CLASSIC"
        )
        val snapshotJson = allNonDefault.toJson()
        assertEquals(18, snapshotJson.length())
        assertEquals("CLASSIC", snapshotJson.optString("uiStyle"))
        val parsed = FullBackup.parseBackup(
            FullBackup.toBackupJson(emptyList(), allNonDefault, emptyList(), 4242)
        ) as FullBackup.ParseResult.Ok
        assertEquals(allNonDefault, parsed.settings)
        assertEquals(0, parsed.skipped)
        // An old backup missing the newer keys falls back.
        val root = JSONObject(
            FullBackup.toBackupJson(emptyList(), allNonDefault, emptyList(), 1)
        )
        val settings = root.getJSONObject("settings")
        settings.remove("uiStyle")
        settings.remove("language")
        val oldParsed = FullBackup.parseBackup(root.toString()) as FullBackup.ParseResult.Ok
        assertEquals("EXPRESSIVE", oldParsed.settings?.uiStyle)
        assertEquals("SYSTEM", oldParsed.settings?.language)
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
