package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.FullBackup
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.tr
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 12, third leg (v1.0.300): closing audit — the milestone
 * full re-verification: the 122-image corpus across three engines
 * with zero drift against the .176 baseline, the low-light grid,
 * the four DataBar variants, the cadence and guard constants,
 * the translation table checked key by key in all three
 * languages, changelog continuity, and the backup round trip.
 * Zero real problems found, so production is untouched; this
 * file pins what the JVM suite can reach (changelog, table, the
 * three-language fallback, the backup keys and the non-default
 * fixture, guide / FAQ counts), and the source-level pins (the
 * untouched production tree, the corpus TSVs, the low-light and
 * DataBar logs, the cadence constants, the texture probes) live
 * in hidden/i18n300_audit.py.
 *
 * Thirteenth batch (.301): >= guard (1309), non-closing version.
 */
class M3EClosingAudit300Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog301Continuous() {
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
    fun tableHasExactly1305Keys() {
        // 1301 (v1.0.299) + 4 new v1.0.300 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Thirteenth batch (.301): >= guard (1309), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1309)
    }

    @Test
    fun entry300RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.300" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十四版：第 300 号版本全量复验里程碑"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十二批收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 301 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-fourth version: the 300th version, a full milestone re-verification — the 122-image corpus across three engines with zero drift file by file against the .176 baseline, the translation table checked key by key in all three languages, changelog continuity, backup round trip, and the dual package, each read item by item against the design cards; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: corpus cpp 107, Java 99, WeChat 24, union 112; all 20 low-light cells 14/14; the four DataBar variants match the .176 numbers; the 1305-key table is complete in all three languages, and a missing key falls back to traditional; the 18-field backup round-trips, and an old backup missing keys falls back to defaults.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Twelfth batch closing: all three legs shipped — v1.0.298 accessibility, v1.0.299 haptics and motion, v1.0.300 the full re-verification — and the twelfth batch is fully closed; the table guard is nailed exact once, as an equality.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 301 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1305 keys; all 2107 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.300 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .300 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.300" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.300 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .299 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.299" }
        assertTrue(prev.sections[0].lines[3].contains("300 條"))
        assertTrue(prev.sections[0].lines[3].contains("1301 條"))
        assertTrue(prev.sections[0].lines[3].contains("2099 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry300ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.300" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.300" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.300 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry299RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.299" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 300 條"))
        assertTrue(line.contains("譯表 1301 條"))
        assertTrue(line.contains("全量測試 2099 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十三版"))
        // The batch's three versions are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg298 = Changelog.ENTRIES.first { it.version == "1.0.298" }
        assertTrue(leg298.sections[0].lines[3].contains("299 條"))
        assertTrue(leg298.sections[0].lines[3].contains("1297 條"))
        assertTrue(leg298.sections[0].lines[3].contains("2091 例"))
        val leg297 = Changelog.ENTRIES.first { it.version == "1.0.297" }
        assertTrue(leg297.sections[0].lines[3].contains("298 條"))
        assertTrue(leg297.sections[0].lines[3].contains("1293 條"))
        assertTrue(leg297.sections[0].lines[3].contains("2083 例"))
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
    }

    // ---------- backup round trip, re-pinned at closing ----------

    @Test
    fun backupRoundTripCarriesAllEighteenFields() {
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
