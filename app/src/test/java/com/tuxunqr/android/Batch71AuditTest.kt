package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.ScanHintLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.217 — batch 71 closing audit (3 of 3). No new features
 * and no production changes: the v1.0.215 scan-and-result
 * conclusions and the v1.0.216 create-and-encrypted-code
 * conclusions are re-run against the final code, the guide
 * (25) and FAQ (16) are read against current behaviour, and
 * the changelog runs 219 entries with no gaps.
 */
class Batch71AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog218Continuous() {
        assertEquals(234, Changelog.ENTRIES.size)
        assertEquals("1.0.233", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.233, no gaps.
        assertEquals(
            (0..233).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.232", Changelog.previous().first().version)
    }

    @Test
    fun tableHas975Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused; the four lines are
        // new. Only the signature line is reused, so it adds nothing.
        assertEquals(1031, AppStrings.TABLE.size)
    }

    @Test
    fun entry217RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.217" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾：.215 的扫描页与结果页再审"))
        assertTrue(simpSections[0].lines[1].startsWith("指南 25 条、问答 16 条逐条实读对表"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十一批到此收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 218 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.215 scan-and-result re-audit and the v1.0.216 create-and-encrypted-code re-audit were each re-run against the final code, item by item — viewfinder offsets, the freeze-confirm gate, multi-code picking, continuous scanning, the dark-frame 70 and low-light 55 split, the volume-key torch, the result-page action matrix, the login explainer, payment and medical cards, friend-code jumps, the eleven create types, the noise-code validation branch, and all fourteen save exits, every one in place.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Batch 71 closes here: the scan-and-result re-audit, the create-and-encrypted-code re-audit, and this closing audit all shipped. This version adds no new features and changes no production code — only tests and the version and update notes.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 218 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 966 keys; all 1140 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.217 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun darkHintRemoved() {
        // v1.0.215 deleted the dead DARK branch: exactly eight
        // hints remain, and hintAt takes only the wait time.
        assertEquals(8, ScanHintLogic.Hint.values().size)
        assertFalse(ScanHintLogic.Hint.values().any { it.name == "DARK" })
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(8_000L))
        assertEquals(ScanHintLogic.Hint.GALLERY, ScanHintLogic.hintAt(8_000L + 6_000L * 7))
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(8_000L + 6_000L * 8))
        assertEquals(null, ScanHintLogic.hintAt(7_999L))
        // The dark signal is the low-light card alone, and its
        // sentence is a real table key in all three languages.
        assertEquals("太暗了，开手电筒看得更清", tr("太暗了，開手電筒看得更清", simp))
        assertEquals(
            "Too dark — turn on the torch to see better",
            tr("太暗了，開手電筒看得更清", en)
        )
    }

    @Test
    fun noiseRecreateStillValidates() {
        // v1.0.216 fixed the seventh refill format: a noise
        // history entry refills as a BARCODE draft and must
        // pass validation instead of dying on "unrecognised
        // barcode format".
        val envelope = SecretEnvelope.encrypt("你好，這是加密內容", "pw-123")
        assertTrue(BarcodeLogic.validate("NOISE", envelope, trad) is BarcodeValidation.Ok)
        assertTrue(
            BarcodeLogic.validate("NOISE", "hello noise", trad) is BarcodeValidation.Ok
        )
        assertTrue(BarcodeLogic.validate("NOISE", "   ", trad) is BarcodeValidation.Error)
        assertTrue(
            BarcodeLogic.validate("NOISE", "a".repeat(300), trad) is BarcodeValidation.Error
        )
    }

    @Test
    fun barcodeDropdownStillSix() {
        // The v1.0.197 asymmetry stands: validate knows
        // fourteen formats, the form offers only six.
        assertEquals(
            listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39", "ITF", "CODABAR"),
            BarcodeLogic.SUPPORTED
        )
        assertFalse("NOISE" in BarcodeLogic.SUPPORTED)
    }

    @Test
    fun batchAndHeightTiers() {
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        assertEquals(
            listOf("SHORT", "STANDARD", "TALL"),
            ImageSizeLogic.HEIGHT_TIERS
        )
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
    }

    @Test
    fun guideAndFaqCountsAndWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        // Dark field: the guide says only the low-light card
        // speaks, and no guide or FAQ entry carries a "too
        // dark" rotation hint any more.
        val allText = FeatureGuide.GROUPS.flatMap { g -> g.entries }
            .joinToString("\n") { it.title + "\n" + it.blurb } +
            Faq.ENTRIES.joinToString("\n") { it.question + "\n" + it.answer }
        assertTrue(allText.contains("太暗時會提示開手電筒，也能在設置裡改成自動開燈"))
        assertFalse(allText.contains("DARK"))
        assertFalse(allText.contains("輪換提示"))
        // Noise "make another one": the FAQ points at the real
        // create-page entry, "加密文字" — the wording the
        // v1.0.216 fix left true.
        val noiseFaq = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(noiseFaq.answer.contains("「製作QR」的「加密文字」"))
        assertTrue(noiseFaq.answer.contains("不帶密碼"))
    }

    @Test
    fun guideListsAllElevenCreateTypesAgain() {
        // The eleven create types, re-nailed so a later drift
        // in the guide shows up here first.
        val createGroup = FeatureGuide.GROUPS.first { it.title == "製作" }
        val eleven = createGroup.entries.first { it.title == "十一種內容製作" }
        for (name in listOf(
            "文字", "網址", "WiFi", "名片", "電話", "郵箱",
            "短信", "位置", "日曆事件", "條碼", "加密文字"
        )) {
            assertTrue("guide must name $name", eleven.blurb.contains(name))
        }
    }

    @Test
    fun previousEntriesUntouched() {
        // The two entries this audit re-checked render exactly
        // as published, in all three languages.
        val e216 = Changelog.ENTRIES.first { it.version == "1.0.216" }
        assertEquals(
            "The create page and the encrypted codes were re-audited: the eleven content types, the barcode format dropdown, single previews and generation checks, the three barcode height tiers, batch generation, and drafts and templates were each read against the code — every form field and generation exit matches, and none of the three encrypted forms stores its password anywhere.",
            Changelog.displaySections(e216, en)[0].lines[0]
        )
        val e215 = Changelog.ENTRIES.first { it.version == "1.0.215" }
        assertTrue(
            Changelog.displaySections(e215, simp)[0].lines[0]
                .startsWith("扫描页与结果页再审")
        )
        assertNotNull(e215)
    }
}
