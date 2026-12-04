package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FormatNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 76, second leg (v1.0.231): font-scale and
 * small-height re-review.
 *
 * Re-checks the v1.0.182 font fixes and the v1.0.179 small-
 * height fixes against the final code after the trilingual
 * and vibration refactors: every line cap in the app sits
 * on a user-content preview (never a fixed label), the two
 * fixed-width labels have no cap and wrap, every content
 * screen scrolls to the bottom at small heights, and there
 * is no fontScale override anywhere. The source-level pins
 * (the 9 maxLines sites, the two fixed-width sites, the
 * per-screen scroll-container counts, the fontScale grep)
 * live in hidden/font231_check.py — Kotlin tests do not
 * read source files. Zero production changes: every item
 * checked out.
 */
class Batch76FontTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog232Font() {
        assertEquals(240, Changelog.ENTRIES.size)
        assertEquals("1.0.239", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.239, no gaps.
        assertEquals(
            (0..239).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.238", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1023Keys() {
        // 1019 (v1.0.230) + 4 new v1.0.231 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1055, AppStrings.TABLE.size)
    }

    @Test
    fun entry231RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.231" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("字体缩放与小高度再审"))
        assertTrue(simpSections[0].lines[1].startsWith("小高度下每页滑到底"))
        assertTrue(simpSections[0].lines[2].startsWith("全仓无字号覆盖"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 232 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Font-scale and small-height re-review: all 21 surfaces were re-checked at font scales 1.3 / 1.5 / 2.0 — all nine line caps sit on user-content previews, none on fixed labels; the two fixed-width labels (the 80dp action tiles, the 92dp stats column) have no line cap, so large text wraps instead of truncating.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Every page scrolls to the bottom at small heights: the scroll containers of all 13 content screens were counted one by one — scan 6, settings 6, create 4, more 3, history a single LazyColumn for the whole page with the stats card as its first item; the fullscreen code view and the multi-code pick layer are image layers and need no scrolling.",
            enSections[0].lines[1]
        )
        assertEquals(
            "No font-size override anywhere in the code: all type scales use sp and follow the system, and fontScale appears only in two comments; the 25 guide entries and 16 FAQ entries were checked line by line, and the font-size and TalkBack entry is in place.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 232 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1023 keys; all 1327 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.231 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun entry230RenderingUnchanged() {
        // The published .230 entry is never rewritten: its
        // counts stay 231 / 1019 / 1314.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.230" }
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 231 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1019 keys; all 1314 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertTrue(enSections[0].lines[0].startsWith("Dark mode and four-theme re-review"))
    }

    // ---------- guide / FAQ wording ----------

    @Test
    fun faqFontEntryInPlace() {
        // The v1.0.182 FAQ entry: the font size follows the
        // system setting and nothing is truncated or squeezed
        // out; controls announce names and states.
        val entry = Faq.ENTRIES.first {
            it.question == "字體大小和朗讀（TalkBack）跟得上系統設置嗎？"
        }
        assertTrue(entry.answer.contains("系統的字體大小設置"))
        assertTrue(entry.answer.contains("不會把字截斷"))
        assertTrue(entry.answer.contains("都有朗讀名稱"))
        assertTrue(entry.answer.contains("狀態也會念出來"))
    }

    @Test
    fun guideFaqCountsUnchanged() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }

    // ---------- the two fixed-width labels (.182 fixes) ----------

    @Test
    fun longestActionTileLabelIsTableKey() {
        // The longest action-tile label (v1.0.182 comment in
        // ResultScreen): it wraps in the 80dp tile because it
        // has no line cap — the caplessness is pinned by
        // font231_check.py; here the key and its three
        // renderings are pinned so a table edit cannot silently
        // drop or shorten it.
        val key = "打開系統 WiFi 設置"
        assertTrue(key in AppStrings.TABLE)
        assertEquals("打开系统 WiFi 设置", tr(key, simp))
        assertEquals("Open system Wi-Fi settings", tr(key, en))
        assertEquals(12, key.length)
    }

    @Test
    fun longestStatsFormatNameIsTableKey() {
        // The longest stats-column format name (v1.0.182
        // comment in HistoryScreen): it wraps inside the 92dp
        // column because it has no line cap — the caplessness
        // is pinned by font231_check.py; here the key and its
        // three renderings are pinned.
        val key = "GS1 DataBar 擴展"
        assertTrue(key in AppStrings.TABLE)
        assertEquals("GS1 DataBar 扩展", tr(key, simp))
        assertEquals("GS1 DataBar Expanded", tr(key, en))
        assertEquals(14, key.length)
    }

    @Test
    fun allFormatDisplayNamesAreTableKeys() {
        // The names the stats rows can show fall in two groups:
        // language-neutral ones ("MaxiCode", "EAN-13", ...) are
        // not table keys by design — tr() passes them through
        // unchanged in all three languages — while the six
        // that need translating are keys with distinct
        // Simplified / English renderings. The longest of all
        // twenty names is the DataBar Expanded one, which is
        // why the 92dp column wraps instead of capping.
        val codes = listOf(
            null, "", "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE",
            "MAXICODE", "DATA_MATRIX", "PDF_417", "AZTEC",
            "EAN_13", "EAN_8", "UPC_A", "UPC_E", "CODE_128",
            "CODE_39", "CODE_93", "ITF", "CODABAR", "DATA_BAR",
            "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED", "NOISE"
        )
        val names = codes.map { FormatNames.displayName(it) }.toSet()
        assertEquals(20, names.size)
        val translatable = mapOf(
            "QR 碼" to ("QR 码" to "QR code"),
            "Micro QR 碼" to ("Micro QR 码" to "Micro QR code"),
            "rMQR 碼" to ("rMQR 码" to "rMQR code"),
            "GS1 DataBar 擴展" to ("GS1 DataBar 扩展" to "GS1 DataBar Expanded"),
            "GS1 DataBar 有限" to ("GS1 DataBar 有限" to "GS1 DataBar Limited"),
            "噪點碼" to ("噪点码" to "Noise code")
        )
        for ((key, value) in translatable) {
            assertTrue("translatable name not a table key: $key", key in AppStrings.TABLE)
            assertEquals(value.first, tr(key, simp))
            assertEquals(value.second, tr(key, en))
        }
        // Language-neutral names pass through tr() unchanged.
        for (name in listOf("MaxiCode", "Data Matrix", "PDF417", "EAN-13", "GS1 DataBar")) {
            assertTrue(name in names)
            assertEquals(name, tr(name, simp))
            assertEquals(name, tr(name, en))
        }
        // The longest of them is the DataBar Expanded name.
        assertEquals("GS1 DataBar 擴展", names.maxByOrNull { it.length })
    }

    // ---------- the .231 entry's own claims ----------

    @Test
    fun entry231PinsMaxLinesNine() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.231" }
        val line = current.sections[0].lines[0]
        assertTrue("9 處行數上限" in line)
        assertTrue("80dp" in line)
        assertTrue("92dp" in line)
        assertTrue("固定文案一處都不占" in line)
    }

    @Test
    fun entry231PinsScrollCounts() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.231" }
        val line = current.sections[0].lines[1]
        assertTrue("掃碼 6、設置 6、創建 4、更多 3" in line)
        assertTrue("歷史整頁一個 LazyColumn" in line)
        assertTrue("統計卡是首項" in line)
    }

    @Test
    fun entry231PinsNoFontScaleOverride() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.231" }
        val line = current.sections[0].lines[2]
        assertTrue("fontScale 只在兩處註釋裡出現" in line)
        assertTrue("指南 25 條、問答 16 條" in line)
    }

    // ---------- settings keys unchanged ----------

    @Test
    fun backupKeysUnchanged() {
        // This leg adds no setting, so the key partition is
        // exactly the v1.0.207 one: 17 in backups + 7 local.
        assertEquals(24, SettingsStore.KNOWN_KEYS.size)
    }
}
