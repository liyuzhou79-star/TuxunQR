package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.WeChatQrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 13, second leg (v1.0.302): volume and startup re-check —
 * both APK sizes tabulated version by version from .266, every new
 * resource checked item by item, the startup path read section by
 * section, and the local package-retention rule verified. Zero real
 * problems found, so production is untouched apart from the routine
 * version bump, the new Changelog entry and its four new table keys;
 * this file pins what the JVM suite can reach (changelog, table,
 * the lazy-load half of the startup contract, the fallback,
 * guide / FAQ counts), and the source-level pins (the size series,
 * the uncompressed breakdown, the .301/.300 entry-level diff, the
 * resource lists, the startup path line by line, the zero
 * MediaMetadataRetriever pin) live in hidden/sweep302.py.
 *
 * Fourteenth batch (.304): >= guard (1321), non-closing version.
 */
class M3EVolumeStartup302Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog303Continuous() {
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
    fun tableHasAtLeast1313Keys() {
        // 1309 (v1.0.301) + 4 new v1.0.302 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.304): >= guard (1321), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1321)
    }

    @Test
    fun entry302RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.302" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十六版：体积与启动复查"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第十三批第二版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 303 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-sixth version: a volume and startup re-check — both APK sizes tabulated version by version, every new resource checked item by item, the startup path read section by section, and the local package-retention rule verified; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: across the 36 versions from .266 to .301 every size step is an alignment stair, .301 differs from .300 only by dex +3,432 bytes, the .so files and the four WeChat model files are byte-identical to .177, and almost all growth is dex from the dual M3E layouts; nothing heavy runs before the first frame, all three engines load lazily, and the startup path never touches user media files.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Thirteenth batch, second version: v1.0.302, the volume and startup re-check, shipped; the table guard stays >= (1313), and the exact pin is reserved for the closing version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 303 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1313 keys; all 2123 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.302 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .302 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.302" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.302 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .301 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.301" }
        assertTrue(prev.sections[0].lines[3].contains("302 條"))
        assertTrue(prev.sections[0].lines[3].contains("1309 條"))
        assertTrue(prev.sections[0].lines[3].contains("2115 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry302ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.302" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.302" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.302 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry301RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.301" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 302 條"))
        assertTrue(line.contains("譯表 1309 條"))
        assertTrue(line.contains("全量測試 2115 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十五版"))
        // The thirteenth batch's legs are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg300 = Changelog.ENTRIES.first { it.version == "1.0.300" }
        assertTrue(leg300.sections[0].lines[3].contains("301 條"))
        assertTrue(leg300.sections[0].lines[3].contains("1305 條"))
        assertTrue(leg300.sections[0].lines[3].contains("2107 例"))
        val leg299 = Changelog.ENTRIES.first { it.version == "1.0.299" }
        assertTrue(leg299.sections[0].lines[3].contains("300 條"))
        assertTrue(leg299.sections[0].lines[3].contains("1301 條"))
        assertTrue(leg299.sections[0].lines[3].contains("2099 例"))
    }

    // ---------- the startup face, JVM-reachable half ----------

    @Test
    fun startupLazyLoadStillHolds() {
        // The .302 re-check re-read the startup path line by line
        // (the .180 / .209 wording, unchanged): the WeChat fallback engine
        // must still cost nothing until a frame actually reaches
        // its decode entry. Same state-relative shape as
        // StartupLazyLoadTest, so the assertions hold whatever
        // order the suite runs the classes in (a sibling test may
        // already have latched the engine off by attempting a real
        // decode on this native-less JVM). The attach half stays a
        // code-audit pin in hidden/sweep302.py: attach is a
        // one-line field store, and no test in this suite touches
        // an Android class (the CI android.jar throws on any of
        // them — the .180 lesson).
        val before = WeChatQrEngine.available
        repeat(3) { WeChatQrEngine.available }
        assertEquals(before, WeChatQrEngine.available)
        assertNull(WeChatQrEngine.decodeGray(ByteArray(0), 0, 0))
        assertNull(WeChatQrEngine.decodeGray(ByteArray(10), -1, 10))
        assertNull(WeChatQrEngine.decodeGray(ByteArray(99), 10, 10))
        assertEquals(before, WeChatQrEngine.available)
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
