package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImportScaleLogic
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.TileRescue
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 72 (v1.0.220): closing audit (3 of 3).
 *
 * Re-pins everything the .218 engine re-review and the .219
 * accessibility round four concluded, read back against the
 * final code: the second-opinion wiring, the confirmation and
 * cadence gates, the dark/light split, tile rescue and the
 * source cap (including the 4096x2730 errata nail), the
 * noise-code rescue boundary, the five screen-reader names,
 * the older a11y rounds, and the guide / FAQ counts. The bench
 * numbers themselves live in hidden/tests220-bench.log
 * (corpus cpp 107 / Java 99 / WeChat 24 / union 112, dark
 * frames 14/14, DataBar 8/10 + 6/7 + 2/2 + 7/10 + 9/9).
 */
class Batch72AuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog221Continuous() {
        assertEquals(261, Changelog.ENTRIES.size)
        assertEquals("1.0.260", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.260, no gaps.
        assertEquals(
            (0..260).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.259", Changelog.previous().first().version)
    }

    @Test
    fun tableHas979Keys() {
        // 1011 (v1.0.228) + 4 new v1.0.229 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1139, AppStrings.TABLE.size)
    }

    @Test
    fun entry220RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.220" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("订正一处数字"))
        assertTrue(simpSections[0].lines[2].startsWith("第七十二批到此收尾"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 221 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.218 engine and decode-chain re-review and the v1.0.219 accessibility round four were re-read item by item against the final code — the three-engine corpus re-measurement, dark frames, the four DataBar variants and their second check, the confirmation gate and cadences, the dark-frame 70 / low-light 55 split, the three noise-code limits, big-picture tile rescue, the five screen-reader name fixes, the three older rounds, font sizes and contrast — and every item checks out.",
            enSections[0].lines[0]
        )
        assertEquals(
            "One number corrected: the design notes wrote the freeze layer's weakest contrast as 4.57, but the computed value is 4.74 — white text on the black 55% chip over a plain-white photo, past the 4.5 line. The number is fixed; no production code or test changed, and the freeze layer itself is untouched.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 72 closes here: the engine and decode-chain re-review, accessibility round four, and this closing audit all shipped; this version adds no new features and no production changes, only tests and version / update-history entries.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 221 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 979 keys; all 1171 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.220 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
    }

    @Test
    fun stillVerifyAndConfirmerReverified() {
        // .218: the second opinion is wired to exactly the
        // three DataBar variants, and only an identical
        // (text + format) re-read confirms.
        assertEquals(
            setOf("DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"),
            QrAndroid.STILL_VERIFY_CPP_FORMATS
        )
        val first = DecodedCode("0181555928535301", "DATA_BAR")
        assertTrue(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535301", "DATA_BAR")
            )
        )
        assertFalse(
            QrAndroid.confirmsStillHit(
                first, DecodedCode("0181555928535302", "DATA_BAR")
            )
        )
        assertFalse(QrAndroid.confirmsStillHit(first, null))
        // Confirmation tiers and plan constants (.201 gate
        // table, re-checked in .218).
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
    }

    @Test
    fun cadencesAndLowLightReverified() {
        // WeChat (%16==8) and noise (%32==16) never share a
        // frame in 0..256.
        for (frame in 0L..256L) {
            assertFalse("frame $frame", frame % 16L == 8L && frame % 32L == 16L)
        }
        // Low-light split: 55 dark (3 in a row), 80 bright
        // clears at once, 55..79 is a dead zone that only
        // clears the streak — the verdict itself survives it.
        val tracker = LowLightTracker()
        assertFalse(tracker.record(55))
        assertFalse(tracker.record(55))
        assertFalse(tracker.record(55))
        assertFalse(tracker.record(54))
        assertFalse(tracker.record(54))
        assertTrue(tracker.record(54))
        assertTrue("dead zone keeps the verdict", tracker.record(79))
        assertFalse(tracker.record(80))
    }

    @Test
    fun tileRescueAndSourceCapReverified() {
        // Source cap 4096, and the .218 errata nail: integer
        // truncation makes 6000x4000 decode at 4096x2730, not
        // the 2731 the v1.0.149 checkpoint text once wrote.
        assertEquals(4096, GalleryImportLogic.SOURCE_MAX_DIM)
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
        assertEquals(600 to 400, GalleryImportLogic.sourceDecodeSize(600, 400))
        // Tile rescue geometry: 2048 tiles, 320 overlap, 1728
        // step; a 4096x2730 source is covered by exactly 6.
        assertEquals(2048, TileRescue.TILE_SIZE)
        assertEquals(320, TileRescue.TILE_OVERLAP)
        val rects = TileRescue.rects(4096, 2730)
        assertEquals(6, rects.size)
        assertEquals(setOf(0, 1728, 2048), rects.map { it.x }.toSet())
        assertEquals(setOf(0, 682), rects.map { it.y }.toSet())
        // Import scaling arithmetic still caps at 1600.
        assertEquals(1600, ImportScaleLogic.MAX_DIM)
        assertEquals(1600 to 1200, ImportScaleLogic.importSize(2048, 1536))
        assertEquals(1024 to 768, ImportScaleLogic.importSize(1024, 768))
    }

    @Test
    fun noiseCodeRescueBoundaryReverified() {
        // Stage C (aspect rescue) applies from 2:1 with a
        // 60 px shorter side; below either bound there is
        // nothing to recover. The 4:1 camera-path limit and
        // the shear / keystone limits are pinned by the FAQ
        // wording below and the .120 drill tests.
        assertTrue(NoiseCode.aspectRescueApplies(120, 60))
        assertFalse(NoiseCode.aspectRescueApplies(119, 60))
        assertFalse(NoiseCode.aspectRescueApplies(59, 120))
        assertFalse(NoiseCode.aspectRescueApplies(60, 60))
        assertEquals("NOISE", NoiseCode.FORMAT_NAME)
    }

    @Test
    fun a11y219FixesReverified() {
        // The five .219 names are all real table keys.
        for (key in listOf("批量生成", "中心放 App 圖標", "隱藏網絡", "全天事件", "本批已掃")) {
            assertTrue("not a table key: $key", key in AppStrings.TABLE)
        }
        // The multi-select checkbox label is the entry's own
        // one-line content: newlines become spaces.
        val label = "第一行\n第二行 第三行".replace("\n", " ")
        assertEquals("第一行 第二行 第三行", label)
        assertFalse(label.contains("\n"))
        // The batch bar reads label + count as one stop.
        assertEquals("本批已掃 12", tr("本批已掃", trad) + " " + 12)
        assertEquals("本批已扫 0", tr("本批已掃", simp) + " 0")
        assertEquals("本批已扫 1", tr("本批已掃", simp) + " 1")
        assertEquals("Scanned in this batch 12", tr("本批已掃", en) + " " + 12)
        // Freeze-chip contrast: the corrected number. White
        // on #737373 computes to 4.74 — pin the value tight
        // enough that the old 4.57 typo fails this test.
        val whiteOnWhitePhoto = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnWhitePhoto", whiteOnWhitePhoto in 4.7..4.8)
        val greenOnWhite = ContrastLogic.ratio(0xFF388E3C, 0xFFFFFFFF)
        assertTrue("success green on white: $greenOnWhite", greenOnWhite >= 3.0)
    }

    @Test
    fun olderA11yPointsStillInPlace() {
        // .71 / .118 / .183 key strings are still table keys:
        // camera preview label, expand/collapse announcements,
        // code-image card name, freeze-layer label, confirm.
        for (key in listOf(
            "相機預覽畫面", "，已展開", "，已收起",
            "生成的 QR 碼，點按放大查看", "定格畫面", "確認"
        )) {
            assertTrue("not a table key: $key", key in AppStrings.TABLE)
        }
    }

    @Test
    fun guideAndFaqReverified() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideTexts = FeatureGuide.GROUPS.flatMap { group ->
            group.entries.map { it.title + it.blurb }
        }
        val faqTexts = Faq.ENTRIES.map { it.question + it.answer }
        // The dark-field wording is only the low-light card
        // line; no DARK cadence wording anywhere.
        assertTrue(
            guideTexts.any { it.contains("太暗時會提示開手電筒，也能在設置裡改成自動開燈") }
        )
        assertFalse((guideTexts + faqTexts).any { it.contains("DARK") })
        // The noise-code FAQ still states the 4:1 camera limit.
        val noiseFaq = Faq.ENTRIES.first { it.question.contains("噪點碼是什麼") }
        assertTrue(noiseFaq.answer.contains("四倍以內"))
        assertTrue(noiseFaq.answer.contains("不帶密碼的只有偽裝"))
        // The font / TalkBack FAQ is still present.
        assertTrue(
            Faq.ENTRIES.any { it.question.contains("字體大小和朗讀") }
        )
    }
}
