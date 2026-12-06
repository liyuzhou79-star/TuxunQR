package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ScanHintLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.286 — M3E twentieth version, scan-page deep re-check.
 * First version of the eighth M3E batch.
 *
 * Pins the one thing this version does: the scan page is re-checked
 * face by face — camera preview, freeze confirmation, multi-code
 * picking, torch, continuous de-duplication, low-light hints,
 * power-save pacing, decode pacing, the confirmation gate, M3E
 * presentation and trilingual copy, each read against the code —
 * and nothing is found to fix, so this version has zero production
 * changes and only adds audit assertions and tests. The source-level
 * pins (each constant, each call site, each shape and title, the
 * untouched classic layout, the untouched production tree) live in
 * hidden/i18n286_audit.py as source checks; this file pins
 * everything the JVM suite can reach: the changelog, the table and
 * the scan page's copy. The .285 nail stays at its published
 * numbers — a roll must never rewrite an old entry's own words.
 *
 * Eighth batch (.287): >= guard (1253), non-closing version.
 */
class M3EScanAuditTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog287Continuous() {
        assertEquals(288, Changelog.ENTRIES.size)
        assertEquals("1.0.287", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.287, no gaps.
        assertEquals(
            (0..287).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.286", Changelog.previous().first().version)
    }

    @Test
    fun tableHasAtLeast1249Keys() {
        // 1245 (v1.0.285) + 4 new v1.0.286 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Eighth batch (.287): >= guard (1253), non-closing
        // version.
        assertTrue(AppStrings.TABLE.size >= 1253)
    }

    @Test
    fun entry286RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.286" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十版：扫码页深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("冻层三处提示条与多码挑选提示条走 small 形状"))
        assertTrue(simpSections[0].lines[2].startsWith("本版零生产改动"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 287 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twentieth version"))
        assertTrue(enSections[0].lines[1].startsWith("The three frozen-layer hint strips"))
        assertTrue(enSections[0].lines[2].startsWith("This version has zero production changes"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 287 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.286 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry286ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.286" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.286" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry285RenderingNailUnchanged() {
        // The v1.0.285 nail stays at its published numbers
        // (286 / 1245 / 1992) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.285" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 286 條"))
        assertTrue(line.contains("譯表 1245 條"))
        assertTrue(line.contains("全量測試 1992 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第十九版"))
    }

    @Test
    fun scanPageCopyKeysStillTranslated() {
        // The scan page re-check changes no copy: its user-facing
        // strings stay the same table keys in all three languages,
        // so no label was renamed or dropped. Values are read off
        // the table, not from memory.
        // Rotating hints, in showing order (NOISE is sixth).
        assertEquals(
            listOf(
                ScanHintLogic.Hint.CLOSER, ScanHintLogic.Hint.SCREEN,
                ScanHintLogic.Hint.GLARE, ScanHintLogic.Hint.ANGLE,
                ScanHintLogic.Hint.PAPER, ScanHintLogic.Hint.NOISE,
                ScanHintLogic.Hint.STEADY, ScanHintLogic.Hint.GALLERY
            ),
            ScanHintLogic.ROTATION
        )
        assertEquals(5, ScanHintLogic.ROTATION.indexOf(ScanHintLogic.Hint.NOISE))
        assertEquals(8_000L, ScanHintLogic.FIRST_AFTER_MS)
        assertEquals(6_000L, ScanHintLogic.ROTATE_MS)
        assertEquals("再靠近一点，让码占满取景框", tr("再靠近一點，讓碼佔滿取景框", simp))
        assertEquals("Move closer so the code fills the frame", tr("再靠近一點，讓碼佔滿取景框", en))
        assertEquals("拍屏幕上的码有波纹时，稍微倾斜手机或离远一点", tr("拍屏幕上的碼有波紋時，稍微傾斜手機或離遠一點", simp))
        assertEquals("If a code on a screen shows ripples, tilt the phone slightly or move farther away", tr("拍屏幕上的碼有波紋時，稍微傾斜手機或離遠一點", en))
        assertEquals("有反光亮斑时，倾斜一下手机避开它", tr("有反光亮斑時，傾斜一下手機避開它", simp))
        assertEquals("If there's a bright reflection, tilt the phone to avoid it", tr("有反光亮斑時，傾斜一下手機避開它", en))
        assertEquals("尽量正对着码，拍得太斜会认不出", tr("盡量正對著碼，拍得太斜會認不出", simp))
        assertEquals("Face the code as straight on as you can — too much of an angle and it won't read", tr("盡量正對著碼，拍得太斜會認不出", en))
        assertEquals("纸上的码有阴影或折痕时，把纸展平、避开阴影", tr("紙上的碼有陰影或折痕時，把紙展平、避開陰影", simp))
        assertEquals("If a code on paper has shadows or creases, flatten the paper and avoid the shadows", tr("紙上的碼有陰影或折痕時，把紙展平、避開陰影", en))
        assertEquals("噪点码要填满取景框中央，避开阴影和折痕，稳住两秒", tr("噪點碼要填滿取景框中央，避開陰影和折痕，穩住兩秒", simp))
        assertEquals("Fill the centre of the frame with the noise code, avoid shadows and creases, and hold steady for two seconds", tr("噪點碼要填滿取景框中央，避開陰影和折痕，穩住兩秒", en))
        assertEquals("把手机拿稳，等它对上焦", tr("把手機拿穩，等它對上焦", simp))
        assertEquals("Hold the phone steady and wait for it to focus", tr("把手機拿穩，等它對上焦", en))
        assertEquals("图里的码？点相册图标可以从照片导入", tr("圖裡的碼？點相冊圖標可以從照片導入", simp))
        assertEquals("Code in a picture? Tap the gallery icon to import a photo", tr("圖裡的碼？點相冊圖標可以從照片導入", en))
        // Low-light card.
        assertEquals("太暗了，开手电筒看得更清", tr("太暗了，開手電筒看得更清", simp))
        assertEquals("Too dark — turn on the torch to see better", tr("太暗了，開手電筒看得更清", en))
        assertEquals("开启", tr("開啟", simp))
        assertEquals("Turn on", tr("開啟", en))
        // Batch bar and batch stats.
        assertEquals("本批已扫", tr("本批已掃", simp))
        assertEquals("Scanned in this batch", tr("本批已掃", en))
        assertEquals("收起", tr("收起", simp))
        assertEquals("Collapse", tr("收起", en))
        assertEquals("展开", tr("展開", simp))
        assertEquals("Expand", tr("展開", en))
        assertEquals("导出本批", tr("導出本批", simp))
        assertEquals("Export this batch", tr("導出本批", en))
        assertEquals("完成", tr("完成", simp))
        assertEquals("Done", tr("完成", en))
        assertEquals("同一条码只记一次，已跳过重复 3 次", tr("同一條碼只記一次，已跳過重複 %s 次", simp).format(3))
        assertEquals("Same code recorded once per batch — skipped 3 repeats", tr("同一條碼只記一次，已跳過重複 %s 次", en).format(3))
        // Import result and end-continuous dialogs.
        assertEquals("导入结果", tr("導入結果", simp))
        assertEquals("Import result", tr("導入結果", en))
        assertEquals("结束连续扫描？", tr("結束連續掃描？", simp))
        assertEquals("End continuous scanning?", tr("結束連續掃描？", en))
        assertEquals("继续扫", tr("繼續掃", simp))
        assertEquals("Keep scanning", tr("繼續掃", en))
        // Freeze layer and multi-code picker.
        assertEquals("确认", tr("確認", simp))
        assertEquals("Confirm", tr("確認", en))
        assertEquals("点画面其他地方取消", tr("點畫面其他地方取消", simp))
        assertEquals("Tap elsewhere on the screen to cancel", tr("點畫面其他地方取消", en))
        assertEquals("定格画面", tr("定格畫面", simp))
        assertEquals("Frozen frame", tr("定格畫面", en))
        assertEquals("这张图里找到 2 个码，点一个标记看它的结果", tr("這張圖裡找到 %s 個碼，點一個標記看它的結果", simp).format(2))
        assertEquals("Found 2 codes in this picture. Tap a marker to see its result.", tr("這張圖裡找到 %s 個碼，點一個標記看它的結果", en).format(2))
        assertEquals("取消", tr("取消", simp))
        assertEquals("Cancel", tr("取消", en))
    }
}
