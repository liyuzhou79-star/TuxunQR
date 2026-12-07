package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.CreateDraft
import com.tuxunqr.android.data.CreateTemplate
import com.tuxunqr.android.data.CreateTemplates
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.BatchGenerateLogic
import com.tuxunqr.android.qr.BatchImportLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.290 — M3E twenty-fourth version, create-page deep re-check.
 * Second version of the ninth M3E batch.
 *
 * Pins the one thing this version does: the create page is
 * re-checked face by face — the eleven content forms, all
 * formats, the barcode height tiers, the fifty-row batch cap,
 * drafts and templates, the saved-image caption, the code-view
 * page's pin and note, noise-code recreation, M3E presentation
 * and trilingual copy, each read against the code — and exactly
 * 3 classes of real issues are found and fixed: seven blocks
 * counted their spacing twice (a wrapping Column with
 * spacedBy(12.dp) kept the original page's Spacer as well),
 * the "fill in example" button and its spacer went straight
 * into the entrance Box as two children so the button covered
 * the gap, and a 2D barcode batch showed a height tier that
 * does nothing. The source-level pins (the untouched classic
 * layout apart from the one batch height-row line, the eight
 * dropped spacedBy, the wrapped example block, the two gated
 * height rows, the twelve entrance blocks, the collapse-proof
 * helpers) live in hidden/i18n290_audit.py as source checks;
 * this file pins everything the JVM suite can reach: the
 * changelog, the table, the logic behind the page and the
 * create page's copy. The .289 nail stays at its published
 * numbers — a roll must never rewrite an old entry's own words.
 *
 * Fourteenth batch (.304): >= guard (1321), non-closing version.
 */
class M3ECreateAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog291Continuous() {
        assertEquals(305, Changelog.ENTRIES.size)
        assertEquals("1.0.304", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.304, no gaps.
        assertEquals(
            (0..304).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.303", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1265Keys() {
        // 1261 (v1.0.289) + 4 new v1.0.290 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.304): >= guard (1321), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1321)
    }

    @Test
    fun entry290RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.290" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十四版：制作页深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("真问题 3 类："))
        assertTrue(simpSections[0].lines[2].startsWith("除该修复外零生产改动："))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 291 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-fourth version"))
        assertTrue(enSections[0].lines[1].startsWith("3 classes of real issues"))
        assertTrue(enSections[0].lines[2].startsWith("Zero production changes apart from those fixes"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 291 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.290 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry290ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.290" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.290" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry289RenderingNailUnchanged() {
        // The v1.0.289 nail stays at its published numbers
        // (290 / 1261 / 2016) — a roll must never rewrite an old
        // entry's own words. The .288 nail (289 / 1257 / 2010)
        // and the .287 nail (288 / 1253 / 2004) stay too, and the
        // new .290 numbers are pinned here.
        val entry287 = Changelog.ENTRIES.first { it.version == "1.0.287" }
        val line287 = entry287.sections[0].lines[3]
        assertTrue(line287.startsWith("更新記錄 1.0.0 至本版共 288 條"))
        assertTrue(line287.contains("譯表 1253 條"))
        assertTrue(line287.contains("全量測試 2004 例"))
        assertTrue(entry287.sections[0].lines[0].startsWith("M3E 第二十一版"))
        val entry288 = Changelog.ENTRIES.first { it.version == "1.0.288" }
        val line288 = entry288.sections[0].lines[3]
        assertTrue(line288.startsWith("更新記錄 1.0.0 至本版共 289 條"))
        assertTrue(line288.contains("譯表 1257 條"))
        assertTrue(line288.contains("全量測試 2010 例"))
        val entry289 = Changelog.ENTRIES.first { it.version == "1.0.289" }
        val line289 = entry289.sections[0].lines[3]
        assertTrue(line289.startsWith("更新記錄 1.0.0 至本版共 290 條"))
        assertTrue(line289.contains("譯表 1261 條"))
        assertTrue(line289.contains("全量測試 2016 例"))
        val entry290 = Changelog.ENTRIES.first { it.version == "1.0.290" }
        val line290 = entry290.sections[0].lines[3]
        assertTrue(line290.startsWith("更新記錄 1.0.0 至本版共 291 條"))
        assertTrue(line290.contains("譯表 1265 條"))
        assertTrue(line290.contains("全量測試 2022 例"))
    }

    @Test
    fun createPageLogicAndCopyKeys() {
        // ---- batch: the 50-row cap (v1.0.37 / v1.0.93) ----
        // splitLines trims and drops blank lines; a 51-line
        // batch is refused by the plan step, and an import that
        // would overflow the cap is truncated and reported.
        assertEquals(50, BatchGenerateLogic.MAX_LINES)
        assertEquals(
            listOf("a", "b"),
            BatchGenerateLogic.splitLines("  a  \n\nb\n   \n")
        )
        val fiftyOne = (1..51).joinToString("\n") { "line$it" }
        assertEquals(51, BatchGenerateLogic.splitLines(fiftyOne).size)
        val merged = BatchImportLogic.merge(
            (1..48).joinToString("\n") { "old$it" },
            (1..5).joinToString("\n") { "new$it" }
        )
        assertEquals(50, merged.totalLines)
        assertEquals(2, merged.addedLines)
        assertTrue(merged.truncated)
        val emptyMerge = BatchImportLogic.merge("", "  \n\n")
        assertEquals(0, emptyMerge.addedLines)
        assertFalse(emptyMerge.truncated)
        // A bad barcode line fails in the plan, not mid-render.
        val planned = BatchGenerateLogic.plan(
            listOf("4006381333931", "not-a-barcode!!"), "EAN_13", trad
        )
        assertTrue(planned[0] is BatchGenerateLogic.Planned.Ok)
        assertTrue(planned[1] is BatchGenerateLogic.Planned.Failed)

        // ---- barcode height tiers: 1D only, exact numbers ----
        // SHORT 240 / STANDARD 360 / TALL 600 at native width
        // 960; an unknown tier falls back to standard.
        assertEquals(240, ImageSizeLogic.nativeHeight("SHORT"))
        assertEquals(360, ImageSizeLogic.nativeHeight("STANDARD"))
        assertEquals(600, ImageSizeLogic.nativeHeight("TALL"))
        assertEquals(360, ImageSizeLogic.nativeHeight("BOGUS"))
        assertEquals("STANDARD", ImageSizeLogic.normalizeHeightTier(null))
        // 2D formats ignore the tier in the output geometry:
        // Data Matrix stays square, PDF417 stays 2:1, whatever
        // tier the caller passes — so the height row is a dead
        // control for them (v1.0.290 fix).
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("DATA_MATRIX", 1024, "TALL"))
        assertEquals(1024 to 512, ImageSizeLogic.targetDimensions("PDF_417", 1024, "SHORT"))
        assertEquals(1024 to 1024, ImageSizeLogic.targetDimensions("NOISE", 1024, "TALL"))
        assertEquals(1024 to 256, ImageSizeLogic.targetDimensions("CODE_128", 1024, "SHORT"))
        assertEquals(1024 to 384, ImageSizeLogic.targetDimensions("CODE_128", 1024, "STANDARD"))
        assertEquals(1024 to 640, ImageSizeLogic.targetDimensions("CODE_128", 1024, "TALL"))
        assertTrue(ImageSizeLogic.isOneDimensional("CODE_128"))
        assertFalse(ImageSizeLogic.isOneDimensional("DATA_MATRIX"))
        assertFalse(ImageSizeLogic.isOneDimensional("NOISE"))
        assertFalse(ImageSizeLogic.isOneDimensional("QR_CODE"))

        // ---- noise-code capacity: 289 bytes, 244 plaintext ----
        // Largest grid 57: 57*56-4 data cells, 398 total bytes,
        // 99 parity, 10 frame overhead -> 289 payload bytes.
        // The envelope costs 29 header + 16 GCM tag = 45 bytes,
        // so 244 plaintext bytes is exactly the encrypted-form
        // boundary the copy promises.
        assertEquals(289, NoiseCode.maxPayload(57))
        assertTrue(NoiseCode.fits(289))
        assertFalse(NoiseCode.fits(290))
        assertEquals(289, SecretEnvelope.binaryLength(244))
        assertTrue(SecretEnvelope.binaryLength(245) > 289)

        // ---- noise-code recreation ("make another one") ----
        // A noise entry refills as a barcode draft in the NOISE
        // format (v1.0.216), and the refill validates — the
        // encrypted form round-trips through the envelope text,
        // the plain form through its own text.
        val plainDraft = RecreateLogic.draftFromPayload("hello world", "NOISE")
        assertEquals("BARCODE", plainDraft.type)
        assertEquals("NOISE", plainDraft.barcodeFormat)
        assertEquals("hello world", plainDraft.barcodeInput)
        assertTrue(BarcodeLogic.validate("NOISE", "hello world", trad) is BarcodeValidation.Ok)
        val envelope = SecretEnvelope.encrypt("hello world", "correct horse")
        assertTrue(envelope.startsWith(SecretEnvelope.PREFIX))
        val envDraft = RecreateLogic.draftFromPayload(envelope, "NOISE")
        assertEquals("BARCODE", envDraft.type)
        assertEquals("NOISE", envDraft.barcodeFormat)
        assertTrue(BarcodeLogic.validate("NOISE", envelope, trad) is BarcodeValidation.Ok)
        assertEquals("hello world", SecretEnvelope.decrypt(envelope, "correct horse"))
        // Recognition-only formats still cannot be recreated.
        assertTrue(RecreateCodeLogic.plan("MICRO_QR_CODE", "x", trad) is RecreateCodeLogic.Plan.Blocked)
        assertTrue(RecreateCodeLogic.plan("QR_CODE", "x", trad) is RecreateCodeLogic.Plan.Render)

        // ---- drafts and templates never hold a password ----
        // The draft has no secret field at all (v1.0.107/108):
        // a JSON round-trip carries the height tier but no
        // password-shaped key, and the template list caps at 20.
        val draft = CreateDraft(type = "WIFI", ssid = "HomeNet", barcodeHeight = "TALL")
        val roundTripped = CreateDraft.fromJson(draft.toJson())
        assertEquals("TALL", roundTripped?.barcodeHeight)
        assertEquals("HomeNet", roundTripped?.ssid)
        assertFalse(draft.toJson().contains("secretText"))
        assertFalse(draft.toJson().contains("secretPassword"))
        assertEquals(20, CreateTemplates.MAX_TEMPLATES)
        assertEquals("WiFi · HomeNet", CreateTemplates.defaultName(draft, trad))
        val full = (20 downTo 1).map { CreateTemplate(it.toLong(), "t$it", draft) }
        val added = CreateTemplates.add(full, CreateTemplate(21L, "t21", draft))
        assertEquals(20, added.size)
        assertEquals(21L, added.first().id)
        assertFalse(added.any { it.id == 1L })

        // ---- create page copy keys still translated ----
        // Values are read off the table, not from memory.
        assertEquals("文字", tr("文字", simp))
        assertEquals("Text", tr("文字", en))
        assertEquals("网址", tr("網址", simp))
        assertEquals("Link", tr("網址", en))
        assertEquals("名片", tr("名片", simp))
        assertEquals("Contact card", tr("名片", en))
        assertEquals("日历事件", tr("日曆事件", simp))
        assertEquals("Calendar event", tr("日曆事件", en))
        assertEquals("加密文字", tr("加密文字", simp))
        assertEquals("Encrypted text", tr("加密文字", en))
        assertEquals("批量生成", tr("批量生成", simp))
        assertEquals("Batch generate", tr("批量生成", en))
        assertEquals("每行一个内容，一次生成多个", tr("每行一個內容，一次生成多個", simp))
        assertEquals("One item per line — make several at once", tr("每行一個內容，一次生成多個", en))
        assertEquals("从文件导入", tr("從文件導入", simp))
        assertEquals("Import from file", tr("從文件導入", en))
        assertEquals("常用模板", tr("常用模板", simp))
        assertEquals("Common templates", tr("常用模板", en))
        assertEquals("存为模板", tr("存為模板", simp))
        assertEquals("Save as template", tr("存為模板", en))
        assertEquals("已存为模板", tr("已存為模板", simp))
        assertEquals("Saved as template", tr("已存為模板", en))
        assertEquals("填入范例", tr("填入範例", simp))
        assertEquals("Fill in a sample", tr("填入範例", en))
        assertEquals("生成 QR 码", tr("生成 QR 碼", simp))
        assertEquals("Make a QR code", tr("生成 QR 碼", en))
        assertEquals("生成条码", tr("生成條碼", simp))
        assertEquals("Make a barcode", tr("生成條碼", en))
        assertEquals("文字内容", tr("文字內容", simp))
        assertEquals("Text content", tr("文字內容", en))
        assertEquals("条码内容", tr("條碼內容", simp))
        assertEquals("Barcode content", tr("條碼內容", en))
        assertEquals("条码格式", tr("條碼格式", simp))
        assertEquals("Barcode format", tr("條碼格式", en))
        assertEquals("颜色", tr("顏色", simp))
        assertEquals("Color", tr("顏色", en))
        assertEquals("纠错等级（越高越耐遮挡，码也越密）", tr("糾錯等級（越高越耐遮擋，碼也越密）", simp))
        assertEquals("Error correction level (higher survives more damage, but the code gets denser)", tr("糾錯等級（越高越耐遮擋，碼也越密）", en))
        assertEquals("中心放 App 图标", tr("中心放 App 圖標", simp))
        assertEquals("App icon in the middle", tr("中心放 App 圖標", en))
        assertEquals("保存尺寸（像素）", tr("保存尺寸（像素）", simp))
        assertEquals("Save size (pixels)", tr("保存尺寸（像素）", en))
        assertEquals("条码高度", tr("條碼高度", simp))
        assertEquals("Barcode height", tr("條碼高度", en))
        assertEquals("矮", tr("矮", simp))
        assertEquals("Short", tr("矮", en))
        assertEquals("标准", tr("標準", simp))
        assertEquals("Standard", tr("標準", en))
        assertEquals("高", tr("高", simp))
        assertEquals("Tall", tr("高", en))
        assertEquals("图片标题（可选）", tr("圖片標題（可選）", simp))
        assertEquals("Picture title (optional)", tr("圖片標題（可選）", en))
        assertEquals("保存到下载", tr("保存到下載", simp))
        assertEquals("Save to Downloads", tr("保存到下載", en))
        assertEquals("分享", tr("分享", simp))
        assertEquals("Share", tr("分享", en))
        assertEquals("打印", tr("打印", simp))
        assertEquals("Print", tr("打印", en))
        assertEquals("全部保存到下载", tr("全部保存到下載", simp))
        assertEquals("Save all to Downloads", tr("全部保存到下載", en))
        assertEquals("分享全部", tr("分享全部", simp))
        assertEquals("Share all", tr("分享全部", en))
        assertEquals("生成了 %s 个", tr("生成了 %s 個", simp))
        assertEquals("Made %s", tr("生成了 %s 個", en))
        assertEquals("普通 QR", tr("普通 QR", simp))
        assertEquals("Plain QR", tr("普通 QR", en))
        assertEquals("噪点码", tr("噪點碼", simp))
        assertEquals("Noise code", tr("噪點碼", en))
        assertEquals("加密（需要密码）", tr("加密（需要密碼）", simp))
        assertEquals("Encrypted (needs a password)", tr("加密（需要密碼）", en))
        assertEquals("查看 QR 码", tr("查看 QR 碼", simp))
        assertEquals("View QR code", tr("查看 QR 碼", en))
        assertEquals("复制全部", tr("複製全部", simp))
        assertEquals("Copy all", tr("複製全部", en))
        assertEquals("已置顶", tr("已置頂", simp))
        assertEquals("Pinned", tr("已置頂", en))
        assertEquals("备注已保存", tr("備註已保存", simp))
        assertEquals("Note saved", tr("備註已保存", en))
    }
}
