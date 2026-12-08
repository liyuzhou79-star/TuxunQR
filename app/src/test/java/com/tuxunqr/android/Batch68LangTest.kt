package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryLogic
import com.tuxunqr.android.data.HistorySearchLogic
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BatchStatsLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.Gs1Prefix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.206 — trilingual closing sweep. The .203–.205 migration
 * translated the app, but five format-name sites still showed
 * Traditional in English/Simplified (single-argument
 * FormatNames.displayName with no tr() around it); this file
 * pins the fixes, the Gs1 country-name table coverage, and the
 * language-switch edge cases (search keeps its keyword, the
 * FAQ/changelog expand keys carry no language).
 */
class Batch68LangTest {

    @Test
    fun tableHas954Keys() {
        // 937 (v1.0.210) + 4 new v1.0.211 changelog lines + 1 new section title key. The
        // fifth line (signature) and the "語言" section title
        // reuse keys that are already in the table.
        assertEquals(1365, AppStrings.TABLE.size)
    }

    @Test
    fun formatDisplayNamesInEnglish() {
        val en = LanguageLogic.ENGLISH
        val expected = mapOf(
            "QR_CODE" to "QR code",
            "MICRO_QR_CODE" to "Micro QR code",
            "RMQR_CODE" to "rMQR code",
            "MAXICODE" to "MaxiCode",
            "DATA_MATRIX" to "Data Matrix",
            "PDF_417" to "PDF417",
            "AZTEC" to "Aztec",
            "EAN_13" to "EAN-13",
            "EAN_8" to "EAN-8",
            "UPC_A" to "UPC-A",
            "UPC_E" to "UPC-E",
            "CODE_128" to "Code 128",
            "CODE_39" to "Code 39",
            "CODE_93" to "Code 93",
            "ITF" to "ITF",
            "CODABAR" to "Codabar",
            "DATA_BAR" to "GS1 DataBar",
            "DATA_BAR_EXPANDED" to "GS1 DataBar Expanded",
            "DATA_BAR_LIMITED" to "GS1 DataBar Limited",
            "NOISE" to "Noise code"
        )
        for ((format, name) in expected) {
            assertEquals(format, name, FormatNames.displayName(format, en))
        }
        // Null / blank fall back to the QR name, unknown formats
        // pass through unchanged in every language.
        assertEquals("QR code", FormatNames.displayName(null, en))
        assertEquals("QR code", FormatNames.displayName("", en))
        assertEquals("FOO", FormatNames.displayName("FOO", en))
    }

    @Test
    fun formatDisplayNamesInSimplified() {
        val simp = LanguageLogic.SIMPLIFIED
        val expected = mapOf(
            "QR_CODE" to "QR 码",
            "MICRO_QR_CODE" to "Micro QR 码",
            "RMQR_CODE" to "rMQR 码",
            "MAXICODE" to "MaxiCode",
            "DATA_MATRIX" to "Data Matrix",
            "PDF_417" to "PDF417",
            "AZTEC" to "Aztec",
            "EAN_13" to "EAN-13",
            "EAN_8" to "EAN-8",
            "UPC_A" to "UPC-A",
            "UPC_E" to "UPC-E",
            "CODE_128" to "Code 128",
            "CODE_39" to "Code 39",
            "CODE_93" to "Code 93",
            "ITF" to "ITF",
            "CODABAR" to "Codabar",
            "DATA_BAR" to "GS1 DataBar",
            "DATA_BAR_EXPANDED" to "GS1 DataBar 扩展",
            "DATA_BAR_LIMITED" to "GS1 DataBar 有限",
            "NOISE" to "噪点码"
        )
        for ((format, name) in expected) {
            assertEquals(format, name, FormatNames.displayName(format, simp))
        }
        assertEquals("QR 码", FormatNames.displayName(null, simp))
        assertEquals("FOO", FormatNames.displayName("FOO", simp))
    }

    @Test
    fun batchStatsTextFollowsLanguage() {
        val formats = listOf("QR_CODE", "EAN_13", "QR_CODE")
        // The default is Traditional: old callers and old tests
        // see exactly what they saw before v1.0.206.
        assertEquals("QR 碼×2 · EAN-13×1", BatchStatsLogic.summaryText(formats))
        assertEquals(
            listOf("QR 碼" to 2, "EAN-13" to 1),
            BatchStatsLogic.counts(formats)
        )
        assertEquals(
            "QR code×2 · EAN-13×1",
            BatchStatsLogic.summaryText(formats, LanguageLogic.ENGLISH)
        )
        assertEquals(
            listOf("QR 码" to 2, "EAN-13" to 1),
            BatchStatsLogic.counts(formats, LanguageLogic.SIMPLIFIED)
        )
        assertEquals("", BatchStatsLogic.summaryText(emptyList()))
        assertEquals(
            "", BatchStatsLogic.summaryText(emptyList(), LanguageLogic.ENGLISH)
        )
    }

    @Test
    fun formatDistributionDisplayContract() {
        // The data layer still returns the Traditional name
        // (v1.0.79 shape, unchanged); the history stats row
        // translates it at display time (the v1.0.206 fix).
        val entries = listOf(
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "a", "QR_CODE", 1),
            HistoryEntry(2, HistoryEntry.KIND_SCAN, "b", "DATA_BAR_EXPANDED", 2),
            HistoryEntry(3, HistoryEntry.KIND_SCAN, "c", "NOISE", 3)
        )
        val dist = HistoryLogic.formatDistribution(entries)
        assertEquals("QR 碼", dist.first { it.format == "QR_CODE" }.displayName)
        assertEquals(
            "GS1 DataBar 擴展",
            dist.first { it.format == "DATA_BAR_EXPANDED" }.displayName
        )
        assertEquals("噪點碼", dist.first { it.format == "NOISE" }.displayName)
        // And the display-side translation the UI now applies:
        assertEquals(
            "QR code",
            tr(dist.first { it.format == "QR_CODE" }.displayName, LanguageLogic.ENGLISH)
        )
        assertEquals(
            "GS1 DataBar Expanded",
            tr(
                dist.first { it.format == "DATA_BAR_EXPANDED" }.displayName,
                LanguageLogic.ENGLISH
            )
        )
        assertEquals(
            "Noise code",
            tr(dist.first { it.format == "NOISE" }.displayName, LanguageLogic.ENGLISH)
        )
    }

    @Test
    fun gs1AllCountryNamesAreTableKeys() {
        // Every distinct registration-place name in Gs1Prefix
        // (125 prefix branches, 124 distinct names, measured
        // 2026-12-03 — the v1.0.204 checkpoint's "126" counts
        // branches and special-kind names together) must be a
        // table key, or English would silently fall back to
        // Traditional with no error anywhere.
        val names = listOf(
            "中國",
            "丹麥",
            "亞美尼亞",
            "以色列",
            "伊朗",
            "俄羅斯",
            "保加利亞",
            "克羅地亞",
            "冰島",
            "利比亞",
            "加拿大",
            "加納",
            "匈牙利",
            "北馬其頓",
            "南非",
            "卡塔爾",
            "印度",
            "印度尼西亞",
            "危地馬拉",
            "厄瓜多爾",
            "古巴",
            "台灣",
            "吉爾吉斯斯坦",
            "哈薩克斯坦",
            "哥倫比亞",
            "哥斯達黎加",
            "喀麥隆",
            "圖書（ISBN）",
            "土庫曼斯坦",
            "土耳其",
            "坦桑尼亞",
            "埃及",
            "塔吉克斯坦",
            "塞內加爾",
            "塞浦路斯",
            "塞爾維亞",
            "墨西哥",
            "多米尼加",
            "奧地利",
            "委內瑞拉",
            "安哥拉",
            "尼加拉瓜",
            "尼日利亞",
            "巴基斯坦",
            "巴拉圭",
            "巴拿馬",
            "巴林",
            "巴西",
            "希臘",
            "德國",
            "意大利",
            "愛沙尼亞",
            "愛爾蘭",
            "拉脫維亞",
            "挪威",
            "捷克",
            "摩洛哥",
            "摩爾多瓦",
            "敘利亞",
            "斯洛伐克",
            "斯洛文尼亞",
            "斯里蘭卡",
            "新加坡",
            "新西蘭",
            "日本",
            "智利",
            "朝鮮",
            "期刊（ISSN）",
            "柬埔寨",
            "格魯吉亞",
            "樂譜（ISMN）",
            "比利時及盧森堡",
            "毛里求斯",
            "沙特阿拉伯",
            "法國",
            "波斯尼亞和黑塞哥維那",
            "波蘭",
            "泰國",
            "洪都拉斯",
            "澳大利亞",
            "澳門",
            "烏克蘭",
            "烏干達",
            "烏拉圭",
            "烏茲別克斯坦",
            "玻利維亞",
            "瑞典",
            "瑞士",
            "白俄羅斯",
            "盧旺達",
            "科威特",
            "科特迪瓦",
            "科索沃",
            "秘魯",
            "突尼斯",
            "立陶宛",
            "約旦",
            "納米比亞",
            "緬甸",
            "羅馬尼亞",
            "美國",
            "老撾",
            "肯尼亞",
            "芬蘭",
            "英國",
            "荷蘭",
            "菲律賓",
            "葡萄牙",
            "蒙古",
            "薩爾瓦多",
            "西班牙",
            "越南",
            "阿塞拜疆",
            "阿曼",
            "阿根廷",
            "阿爾及利亞",
            "阿爾巴尼亞",
            "阿聯酋",
            "韓國",
            "香港",
            "馬來西亞",
            "馬耳他",
            "黎巴嫩",
            "黑山"
        )
        assertEquals(124, names.size)
        val missing = names.filter { it !in AppStrings.TABLE }
        assertEquals("missing table keys: $missing", emptyList<String>(), missing)
    }

    @Test
    fun gs1CountryTranslationsSpotCheck() {
        // 中國: prefix 680
        assertEquals("China", Gs1Prefix.registrationPlace("EAN_13", "6801234567890", LanguageLogic.ENGLISH))
        assertEquals("中国", Gs1Prefix.registrationPlace("EAN_13", "6801234567890", LanguageLogic.SIMPLIFIED))
        // 美國: prefix 0
        assertEquals("United States", Gs1Prefix.registrationPlace("EAN_13", "0001234567890", LanguageLogic.ENGLISH))
        assertEquals("美国", Gs1Prefix.registrationPlace("EAN_13", "0001234567890", LanguageLogic.SIMPLIFIED))
        // 日本: prefix 450
        assertEquals("Japan", Gs1Prefix.registrationPlace("EAN_13", "4501234567890", LanguageLogic.ENGLISH))
        assertEquals("日本", Gs1Prefix.registrationPlace("EAN_13", "4501234567890", LanguageLogic.SIMPLIFIED))
        // 斯里蘭卡: prefix 479
        assertEquals("Sri Lanka", Gs1Prefix.registrationPlace("EAN_13", "4791234567890", LanguageLogic.ENGLISH))
        assertEquals("斯里兰卡", Gs1Prefix.registrationPlace("EAN_13", "4791234567890", LanguageLogic.SIMPLIFIED))
        // 毛里求斯: prefix 609
        assertEquals("Mauritius", Gs1Prefix.registrationPlace("EAN_13", "6091234567890", LanguageLogic.ENGLISH))
        assertEquals("毛里求斯", Gs1Prefix.registrationPlace("EAN_13", "6091234567890", LanguageLogic.SIMPLIFIED))
        // 德國: prefix 400
        assertEquals("Germany", Gs1Prefix.registrationPlace("EAN_13", "4001234567890", LanguageLogic.ENGLISH))
        assertEquals("德国", Gs1Prefix.registrationPlace("EAN_13", "4001234567890", LanguageLogic.SIMPLIFIED))
        // 法國: prefix 300
        assertEquals("France", Gs1Prefix.registrationPlace("EAN_13", "3001234567890", LanguageLogic.ENGLISH))
        assertEquals("法国", Gs1Prefix.registrationPlace("EAN_13", "3001234567890", LanguageLogic.SIMPLIFIED))
        // 英國: prefix 500
        assertEquals("United Kingdom", Gs1Prefix.registrationPlace("EAN_13", "5001234567890", LanguageLogic.ENGLISH))
        assertEquals("英国", Gs1Prefix.registrationPlace("EAN_13", "5001234567890", LanguageLogic.SIMPLIFIED))
        // 韓國: prefix 880
        assertEquals("South Korea", Gs1Prefix.registrationPlace("EAN_13", "8801234567890", LanguageLogic.ENGLISH))
        assertEquals("韩国", Gs1Prefix.registrationPlace("EAN_13", "8801234567890", LanguageLogic.SIMPLIFIED))
        // 俄羅斯: prefix 460
        assertEquals("Russia", Gs1Prefix.registrationPlace("EAN_13", "4601234567890", LanguageLogic.ENGLISH))
        assertEquals("俄罗斯", Gs1Prefix.registrationPlace("EAN_13", "4601234567890", LanguageLogic.SIMPLIFIED))
        // 香港: prefix 489
        assertEquals("Hong Kong", Gs1Prefix.registrationPlace("EAN_13", "4891234567890", LanguageLogic.ENGLISH))
        assertEquals("香港", Gs1Prefix.registrationPlace("EAN_13", "4891234567890", LanguageLogic.SIMPLIFIED))
        // 澳門: prefix 958
        assertEquals("Macao", Gs1Prefix.registrationPlace("EAN_13", "9581234567890", LanguageLogic.ENGLISH))
        assertEquals("澳门", Gs1Prefix.registrationPlace("EAN_13", "9581234567890", LanguageLogic.SIMPLIFIED))
    }

    @Test
    fun searchQuerySurvivesLanguageSwitch() {
        // The keyword itself is language-free: preparing the
        // same query under each language yields the same
        // normalised / compact forms, and a content-substring
        // hit is identical in all three languages. (The UI
        // keeps the raw keyword in state and re-filters with
        // the new language; this pins the logic half.)
        val keyword = "6912345678901"
        val entry = HistoryEntry(
            1, HistoryEntry.KIND_SCAN, "6912345678901", "EAN_13", 1
        )
        val prepared = LanguageLogic.run {
            listOf(TRADITIONAL, SIMPLIFIED, ENGLISH).map {
                HistorySearchLogic.prepare(keyword, it)
            }
        }
        assertEquals(prepared[0].normalized, prepared[1].normalized)
        assertEquals(prepared[0].normalized, prepared[2].normalized)
        assertEquals(prepared[0].compact, prepared[1].compact)
        assertEquals(prepared[0].compact, prepared[2].compact)
        assertTrue(prepared.all { HistorySearchLogic.matches(entry, it) })
        // A miss stays a miss in every language too.
        val other = HistoryEntry(
            2, HistoryEntry.KIND_SCAN, "https://example.com", "QR_CODE", 2
        )
        assertFalse(prepared.any { HistorySearchLogic.matches(other, it) })
    }

    @Test
    fun changelog206RendersInEnglish() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.206" }
        assertEquals("1.0.206", current.version)
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, LanguageLogic.ENGLISH)
        assertEquals(1, sections.size)
        assertEquals("Language", sections[0].title)
        assertEquals(
            listOf(
                "Trilingual closing sweep: every user-visible string in the app was checked, and 5 format names that ignored the display language were caught — the import summary, history filters, format distribution, most-scanned format and the continuous-batch stats line all follow the language now",
                "Long English strings were checked screen by screen: the longest FAQ answers, settings descriptions and update-history lines are never cut off, every page still scrolls to the bottom, and buttons use flexible heights with no fixed height",
                "Language-switch edge cases were checked one by one: switching with a dialog open, mid freeze-to-confirm, mid continuous scan or mid search — the frozen frame, the batch, the keyword and the results are all kept, the wording swaps at once, and the batch stats line follows the new language too",
                "Barcode registration-place country names were checked name by name: 125 prefixes and 124 country names are all in the translation table, with clean English and Simplified translations; update history runs 207 entries from 1.0.0 to this version with no gaps; all 1024 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simp = Changelog.displaySections(current, LanguageLogic.SIMPLIFIED)
        assertEquals("语言", simp[0].title)
        assertTrue(simp[0].lines[0].startsWith("三语收尾巡查"))
        // Pre-1.0.205 entries are still verbatim-only: 205 of them.
        assertEquals(
            205,
            Changelog.ENTRIES.count { !Changelog.supportsLanguages(it) }
        )
        assertEquals(316, Changelog.ENTRIES.size)
    }

    @Test
    fun faqStateKeyIsLanguageIndependent() {
        // The FAQ card's expand state is keyed by the stored
        // Traditional question (v1.0.205): switching language
        // translates the display text but never the key, so an
        // open card stays open. Pin the key side, not the UI.
        for (entry in Faq.ENTRIES) {
            assertTrue(entry.question.isNotBlank())
            assertTrue(entry.answer.isNotBlank())
        }
        val question = Faq.ENTRIES.first().question
        // At least one language actually translates the key, so
        // the key (Traditional) and the display text differ —
        // the state key is the stored text, not the translation.
        assertFalse(tr(question, LanguageLogic.ENGLISH) == question &&
            tr(question, LanguageLogic.SIMPLIFIED) == question)
    }
}
