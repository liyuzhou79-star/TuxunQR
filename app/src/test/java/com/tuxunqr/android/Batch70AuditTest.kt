package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsSnapshot
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.214 — audit close-out (batch 70, 3 of 3).
 * No new features: the v1.0.212 settings/permissions conclusions
 * and the v1.0.213 history/data conclusions were re-read against
 * the final code, the guide (25) and FAQ (16) were checked line
 * by line, and the full suite was re-run with no regressions.
 *
 * One real bug found and fixed on the spot: v1.0.213 replaced the
 * export dialog's old sentence in the translation table (new key
 * in, old key out) but never changed the call site — HistoryScreen
 * still passed the old sentence to tr(), which falls back to the
 * Traditional text when a key is missing, so the dialog showed the
 * old Traditional wording in all three languages. The v1.0.213
 * test only pinned the table side ("new sentence in table, old
 * sentence not in table"); a table-side nail cannot see which key
 * a call site passes. The fix is the one-line call-site swap, and
 * the guard for the whole class is the full-tree tr() literal scan
 * (hidden/i18n214/audit214_check.py): 856 literals, zero missing
 * keys after the fix.
 */
class Batch70AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog218Continuous() {
        assertEquals(228, Changelog.ENTRIES.size)
        assertEquals("1.0.227", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.227, no gaps.
        assertEquals(
            (0..227).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
    }

    @Test
    fun tableHas954Keys() {
        // 1003 (v1.0.226) + 4 new v1.0.227 changelog lines. The
        // export-dialog fix reuses the v1.0.213 key: zero new keys.
        assertEquals(1007, AppStrings.TABLE.size)
    }

    @Test
    fun changelog214RendersInAllThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.214" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the v1.0.212 settings-and-permissions re-audit and the v1.0.213 history-and-data re-audit were each re-checked against the final code — the seven switch groups' defaults and behaviour, the six permission notes, the language entry, the 17 backup keys plus 7 local keys, the four filter dimensions and format distribution, Chinese and English search keywords, the export headers and the data page's usage figures. Everything matches.",
                "One real bug fixed: v1.0.213 replaced the export dialog's old sentence, but the call site was missed — and the old sentence had already left the translation table, so the dialog showed the old Traditional sentence in all three languages. The call site now uses the new sentence that lists all five items, and a scan of every translation literal in the codebase finds no missing key left.",
                "All 25 guide entries and 16 FAQ entries were checked line by line against what the app does: the seven settings groups, the three-level payment-code path and the five export items all read the same in all three languages, and the FAQ's backup, noise-code and login-code answers match current behaviour too.",
                "The update history runs 215 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 954 keys; all 1108 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("修了一处真问题"))
        assertTrue(simpSections[0].lines[2].startsWith("指南 25 条"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 215 条"))
        assertFalse(simpSections[0].lines[0].contains("著"))
        assertFalse(simpSections[0].lines[1].contains("著"))
        assertFalse(simpSections[0].lines[2].contains("著"))
        assertFalse(simpSections[0].lines[3].contains("著"))
        // The four new lines are real table keys.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.214 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun exportDialogSentencePair() {
        // Re-pin of the v1.0.213 table-side nail: the new five-item
        // sentence renders in all three languages, the old one is
        // no longer a table key at all.
        val sentence = "選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。"
        assertEquals(
            "选一种格式，接着挑保存位置。内容包括类型、格式、内容、时间和收藏，有备注时也会带上备注。",
            tr(sentence, simp)
        )
        assertEquals(
            "Pick a format, then pick where to save. The content covers type, format, content, time and favorites — and the note too, when there is one.",
            tr(sentence, en)
        )
        assertFalse(
            AppStrings.TABLE.containsKey(
                "選一種格式，接著挑保存位置。內容包括類型、內容和時間，有備註時也會帶上備註。"
            )
        )
    }

    @Test
    fun changelog213EntryUnchanged() {
        // The audit touched no old entry: the v1.0.213 entry still
        // opens with the history re-audit line, word for word.
        val old = Changelog.ENTRIES.first { it.version == "1.0.213" }
        assertEquals("歷史", old.sections[0].title)
        assertTrue(
            old.sections[0].lines[0].startsWith(
                "歷史頁再審：篩選四維（類型／格式／時間／排序）"
            )
        )
    }

    @Test
    fun guideHas25EntriesAndSettingsListsSevenGroups() {
        assertEquals(25, FeatureGuide.entryCount())
        val settings = FeatureGuide.GROUPS.flatMap { it.entries }
            .first { it.title == "設置" }
        assertEquals(
            "通用、掃描、製作、外觀、數據、權限、關於，都分好組了",
            settings.blurb
        )
        assertEquals(
            "通用、扫描、制作、外观、数据、权限、关于，都分好组了",
            tr(settings.blurb, simp)
        )
        assertEquals(
            "General, scan, create, appearance, data, permissions and about — all grouped",
            tr(settings.blurb, en)
        )
    }

    @Test
    fun faqHas16EntriesAndPaymentPathIsThreeLevels() {
        assertEquals(16, Faq.ENTRIES.size)
        val payment = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        // The switch lives on the third-level habits page, not on
        // the scan page the old wording pointed at.
        assertTrue(payment.answer.contains("設置 → 掃描 → 掃描習慣"))
        assertFalse(payment.answer.contains("在「設置 → 掃描」裡開"))
        assertTrue(tr(payment.answer, simp).contains("设置 → 扫描 → 扫描习惯"))
        assertTrue(tr(payment.answer, en).contains("Settings → Scan → Scan habits"))
    }

    @Test
    fun auditSectionTitleRendersInAllThreeLanguages() {
        // Re-pin of the v1.0.211 fix: the "Audit" section title is
        // a real table key, not Traditional text showing through.
        val current = Changelog.ENTRIES.first { it.version == "1.0.214" }
        assertEquals("審計", current.sections[0].title)
        assertEquals("审计", Changelog.displaySections(current, simp)[0].title)
        assertEquals("Audit", Changelog.displaySections(current, en)[0].title)
    }

    @Test
    fun snapshotDefaultsMirrorSettingsDefaults() {
        // The v1.0.212 defaults, re-pinned at the data layer: the
        // snapshot's defaulted fields must agree with what
        // Stores.kt hands out when nothing is stored yet.
        val snapshot = SettingsSnapshot(
            theme = null,
            vibrateOnScan = true,
            soundOnScan = true,
            invertScan = true,
            autoCopyOnScan = false,
            autoOpenUrlOnScan = false,
            continuousAutoSave = true,
            viewfinderSize = "MEDIUM",
            autoTorchOnLowLight = false,
            defaultEcLevel = "M"
        )
        assertTrue(snapshot.keepScreenOnScan)
        assertFalse(snapshot.powerSaveScan)
        assertEquals("HOME", snapshot.startDestination)
        assertEquals("SYSTEM", snapshot.appearanceMode)
        assertFalse(snapshot.continuousDedupeOnce)
        assertFalse(snapshot.autoOpenPaymentCode)
        assertEquals("SYSTEM", snapshot.language)
    }
}
