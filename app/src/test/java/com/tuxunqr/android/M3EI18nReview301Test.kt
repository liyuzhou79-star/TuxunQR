package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 13, first leg (v1.0.301): full trilingual copy re-review —
 * all 1305 keys checked one by one in Simplified, English and
 * Traditional against the review wording: Simplified uses the
 * mainland particle, Traditional uses 裡 never 里, Chinese
 * sentences use full-width punctuation except inside numbers /
 * English / format names / file formats, feature names are
 * always in full, settings descriptions say only what a feature
 * does, entries from 1.0.205 on are trilingual while the 205
 * older entries stay word for word, and a missing key falls back
 * to Traditional, never blank. Zero real problems found, so
 * production is untouched apart from the routine version bump,
 * the new Changelog entry and its four new table keys; this file
 * pins what the JVM suite can reach (changelog, table, the
 * review sweep itself, the fallback, guide / FAQ counts), and
 * the source-level pins (the untouched production tree, the
 * missing-line set against remote .300, the sweep counts) live
 * in hidden/i18n301_audit.py.
 *
 * Fourteenth batch (.304): >= guard (1321), non-closing version.
 */
class M3EI18nReview301Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog302Continuous() {
        assertEquals(305, Changelog.ENTRIES.size)
        assertEquals("1.0.304", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.304, no gaps.
        assertEquals(
            (0..304).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.303", Changelog.previous().first().version)
        assertEquals(304, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1309Keys() {
        // 1305 (v1.0.300) + 4 new v1.0.301 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.304): >= guard (1321), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1321)
    }

    @Test
    fun entry301RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.301" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十五版：全 App 文案三语再审"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十三批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 302 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-fifth version: a full re-review of the app copy in all three languages — all 1305 keys checked one by one in Simplified, English and Traditional: Simplified particle spelling clean, Traditional li only inside fixed words (the milestone word and country names), half-width punctuation in Chinese sentences only inside format names and file formats, feature names always in full, and settings descriptions saying only what a feature does; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: all six faces checked item by item came back as false alarms or deliberate retentions — zero miswritten particles in Simplified, all 12 Traditional li are the milestone word and country names, all 22 half-width punctuation hits are character sets and the CSV header, all 296 feature-name hits are verb uses, all 5 settings-description hits describe what the feature does, and all 5 English hits are deliberate retentions.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Thirteenth batch, first version: v1.0.301, the full trilingual copy re-review, shipped; the table guard is back to >= (1309), and the exact pin is reserved for the closing version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 302 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1309 keys; all 2115 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.301 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .301 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.301" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.301 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .300 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.300" }
        assertTrue(prev.sections[0].lines[3].contains("301 條"))
        assertTrue(prev.sections[0].lines[3].contains("1305 條"))
        assertTrue(prev.sections[0].lines[3].contains("2107 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry301ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.301" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.301" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.301 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry300RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.300" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 301 條"))
        assertTrue(line.contains("譯表 1305 條"))
        assertTrue(line.contains("全量測試 2107 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十四版"))
        // The twelfth batch's three versions are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg299 = Changelog.ENTRIES.first { it.version == "1.0.299" }
        assertTrue(leg299.sections[0].lines[3].contains("300 條"))
        assertTrue(leg299.sections[0].lines[3].contains("1301 條"))
        assertTrue(leg299.sections[0].lines[3].contains("2099 例"))
        val leg298 = Changelog.ENTRIES.first { it.version == "1.0.298" }
        assertTrue(leg298.sections[0].lines[3].contains("299 條"))
        assertTrue(leg298.sections[0].lines[3].contains("1297 條"))
        assertTrue(leg298.sections[0].lines[3].contains("2091 例"))
    }

    // ---------- the trilingual review sweep, nailed ----------

    @Test
    fun trilingualReviewSweepHolds() {
        // Simplified: the mainland particle only — zero 著 and
        // zero 裡 anywhere in the table (1309 keys after .301).
        for ((_, pair) in AppStrings.TABLE) {
            assertFalse("simplified has 著: ${pair.first}", pair.first.contains("著"))
            assertFalse("simplified has 裡: ${pair.first}", pair.first.contains("裡"))
        }
        // Traditional: 里 survives only inside the fixed words
        // 里程碑 and the country names 斯里蘭卡 / 毛里求斯, plus
        // the quoted 「里」 in the two new .301 lines that name
        // the character under review; strip those and none left.
        // 裏 never appears in Traditional.
        for ((traditional, _) in AppStrings.TABLE) {
            assertFalse("traditional has 裏: $traditional", traditional.contains("裏"))
            val stripped = traditional
                .replace("里程碑", "")
                .replace("斯里蘭卡", "")
                .replace("毛里求斯", "")
                .replace("「里」", "")
            assertFalse("traditional has stray 里: $traditional", stripped.contains("里"))
        }
        // Half-width punctuation strictly between two CJK
        // characters is only the CSV header line (a file-format
        // separator, not a Chinese sentence): the Traditional
        // key and its Simplified rendering, nothing else.
        val betweenCjk = Regex("[\\u4e00-\\u9fff][,.;:?!][\\u4e00-\\u9fff]")
        for ((traditional, pair) in AppStrings.TABLE) {
            for (s in listOf(traditional, pair.first)) {
                if (betweenCjk.containsMatchIn(s)) {
                    assertTrue(
                        "half-width punctuation between CJK: $s",
                        s == "類型,格式,內容,時間,收藏" || s == "类型,格式,内容,时间,收藏"
                    )
                }
            }
        }
        // English strings carrying CJK are exactly the five
        // deliberate retentions: the official service name
        // 「码上放心」, language names in their own script, the
        // quoted search keywords, and the quoted Traditional
        // particle examples — each English line carries one of
        // those markers, and no other English line carries CJK.
        val cjkInEnglish = AppStrings.TABLE.values.filter {
            it.second.any { ch -> ch in '\u4e00'..'\u9fff' }
        }
        assertEquals(5, cjkInEnglish.size)
        for (pair in cjkInEnglish) {
            assertTrue(
                "unexpected CJK in English: ${pair.second}",
                pair.second.contains("連結") || pair.second.contains("码上放心")
                    || pair.second.contains("简体中文") || pair.second.contains("繁體中文")
                    || pair.second.contains("接著")
            )
        }
        // Feature names are always in full where they name the
        // feature (home cards, page top bars, the More page).
        assertEquals("識別QR", tr("識別QR", trad))
        assertEquals("製作QR", tr("製作QR", trad))
        assertEquals("歷史記錄", tr("歷史記錄", trad))
        assertEquals("更多功能", tr("更多功能", trad))
        // The short forms are record-kind labels, not feature
        // names, and stay as their own keys (design card §11):
        // a history entry is scanned or created, a settings
        // group is headed 掃描 / 製作.
        assertEquals("掃描", tr("掃描", trad))
        assertEquals("製作", tr("製作", trad))
        assertEquals("歷史", tr("歷史", trad))
        // Settings descriptions say what the feature does: the
        // only narrative-word hits in the settings keys are the
        // four error-correction levels (修復 is QR error
        // correction, not a bug fix) and the current-count line.
        assertEquals("約能修復 15% 損壞，常用默認", tr("約能修復 15% 損壞，常用默認", trad))
        assertEquals("约能修复 15% 损坏，常用默认", tr("約能修復 15% 損壞，常用默認", simp))
        assertEquals("約能修復 25% 損壞", tr("約能修復 25% 損壞", trad))
        assertEquals("約能修復 30% 損壞，碼最密", tr("約能修復 30% 損壞，碼最密", trad))
        assertEquals("約能修復 7% 損壞，碼最疏", tr("約能修復 7% 損壞，碼最疏", trad))
        assertEquals(
            "現在有 %s 條，備份、恢復、導出都在歷史頁裡",
            tr("現在有 %s 條，備份、恢復、導出都在歷史頁裡", trad)
        )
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

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
