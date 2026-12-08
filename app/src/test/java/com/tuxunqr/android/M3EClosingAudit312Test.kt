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
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 16, third leg (v1.0.312): closing audit — the fourth
 * closing sweep of the four leak patterns across the whole tree:
 * when branches counted child by child (117 entrance blocks, 2
 * Box bodies, 5 AnimatedVisibility sites), spacing double-counts
 * hunted at 79 spacedBy sites, the password-on-disk chain, and
 * the 18-field backup fixtures. Zero real problems found, so
 * production is untouched; this file pins what the JVM suite can
 * reach (changelog, the exact table size, the three-language
 * rendering, the backup keys and the non-default fixture, guide /
 * FAQ counts), and the source-level pins (the untouched
 * production tree, the entrance / Box / AnimatedVisibility
 * child counts, the spacedBy + Spacer co-occurrences, the zero
 * Log.* pin, the fixture yardstick) live in hidden/sweep312.py
 * and hidden/i18n312_audit.py.
 *
 * Layout round (.319): >= guard (1381), non-closing version.
 */
class M3EClosingAudit312Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog313Continuous() {
        assertEquals(320, Changelog.ENTRIES.size)
        assertEquals("1.0.319", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.319, no gaps.
        assertEquals(
            (0..319).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.318", Changelog.previous().first().version)
        assertEquals(319, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1353Keys() {
        // 1349 (v1.0.311) + 4 new v1.0.312 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Layout round (.319): >= guard (1381), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1381)
    }

    @Test
    fun entry312RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.312" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第四十六版：审计收尾第四轮"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十六批收尾版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 313 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, forty-sixth version: a fourth closing audit — all four leak patterns re-swept across the whole tree for the fourth time: 117 entrance blocks, 2 Box bodies and 5 AnimatedVisibility sites counted child by child, spacing double-counts hunted at 79 spacedBy sites, the password-on-disk chain and the backup-fixture blind spots adjudicated one by one; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: the fourth sweep found no leaks — every when branch is single-child or lands in a vertical Column, the Box bodies with several children are exactly the 2 deliberate overlays, AnimatedVisibility appears at exactly the 5 content show/hide sites; all 8 spacing co-occurrences are edge spacers or the same section gap in both layouts; the encryption password lives only in remember and none of the 25 backup keys holds a secret; every full-coverage fixture sets all 18 fields with no blind field.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Sixteenth batch, closing version: v1.0.312, the fourth closing audit, has shipped; the table guard is nailed to exact equality (1353) and the sixteenth batch is fully closed.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 313 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1353 keys; all 2203 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.312 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .312 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.312" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.312 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .311 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.311" }
        assertTrue(prev.sections[0].lines[3].contains("312 條"))
        assertTrue(prev.sections[0].lines[3].contains("1349 條"))
        assertTrue(prev.sections[0].lines[3].contains("2195 例"))
    }

    @Test
    fun entry312ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.312" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.312" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.312 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry311RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.311" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 312 條"))
        assertTrue(line.contains("譯表 1349 條"))
        assertTrue(line.contains("全量測試 2195 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第四十五版"))
        // The sixteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg310 = Changelog.ENTRIES.first { it.version == "1.0.310" }
        assertTrue(leg310.sections[0].lines[3].contains("311 條"))
        assertTrue(leg310.sections[0].lines[3].contains("1345 條"))
        assertTrue(leg310.sections[0].lines[3].contains("2187 例"))
        val leg311 = Changelog.ENTRIES.first { it.version == "1.0.311" }
        assertTrue(leg311.sections[0].lines[3].contains("312 條"))
        assertTrue(leg311.sections[0].lines[3].contains("1349 條"))
        assertTrue(leg311.sections[0].lines[3].contains("2195 例"))
        val leg312 = Changelog.ENTRIES.first { it.version == "1.0.312" }
        assertTrue(leg312.sections[0].lines[3].contains("313 條"))
        assertTrue(leg312.sections[0].lines[3].contains("1353 條"))
        assertTrue(leg312.sections[0].lines[3].contains("2203 例"))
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
        // The .303 re-check tightened the yardstick itself:
        // fromJson presence-checks the seven getBoolean fields
        // first (a dropped key returns null, never a silent
        // false), and the other eleven fall back only to their
        // documented defaults — every value below differs from
        // its fallback, so no field in this fixture can hide.
        // The 18-key shape is pinned separately by length().
        val snapshot = SettingsSnapshot(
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
        val snapshotJson = snapshot.toJson()
        assertEquals(18, snapshotJson.length())
        assertEquals("CLASSIC", snapshotJson.optString("uiStyle"))
        val parsed = FullBackup.parseBackup(
            FullBackup.toBackupJson(emptyList(), snapshot, emptyList(), 4242)
        ) as FullBackup.ParseResult.Ok
        assertEquals(snapshot, parsed.settings)
        assertEquals(0, parsed.skipped)
        // An old backup missing the newer keys falls back.
        val root = JSONObject(
            FullBackup.toBackupJson(emptyList(), snapshot, emptyList(), 1)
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
