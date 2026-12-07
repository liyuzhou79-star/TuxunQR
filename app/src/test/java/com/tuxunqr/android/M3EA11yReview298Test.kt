package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FreezeGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 12, first leg (v1.0.298): accessibility review — TalkBack
 * semantics, content descriptions, the long-press copy and
 * multi-code pick path, and entrance stagger versus accessibility.
 * Zero real problems found, so production is untouched; this file
 * pins what the JVM suite can reach (changelog, table, the
 * accessibility label keys and the per-code marker wording, guide /
 * FAQ counts), and the source-level pins (the untouched production
 * tree, the 13 radio rows, 10 switches, 10 icon buttons, 15 dialog
 * titles, 6 SelectionContainers, the 48dp / 36dp pick geometry, the
 * 117 entrance blocks and 21 collapse-proof helpers) live in
 * hidden/i18n298_audit.py and hidden/sweep298.py.
 *
 * Fourteenth batch (.305): >= guard (1325), non-closing version.
 */
class M3EA11yReview298Test {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog299Continuous() {
        assertEquals(306, Changelog.ENTRIES.size)
        assertEquals("1.0.305", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.305, no gaps.
        assertEquals(
            (0..305).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.304", Changelog.previous().first().version)
        assertEquals(305, Changelog.previous().size)
    }

    @Test
    fun tableHasAtLeast1297Keys() {
        // 1293 (v1.0.297) + 4 new v1.0.298 changelog lines: the
        // section title "審計" is reused; the four lines are new.
        // Only the signature line is reused, so it adds nothing.
        // Fourteenth batch (.305): >= guard (1325), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1325)
    }

    @Test
    fun entry298RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.298" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第三十二版：无障碍复查"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动：四面逐项对表全在位"))
        assertTrue(simpSections[0].lines[2].startsWith("第十二批第一版"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 299 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "M3E, thirty-second version: accessibility review — TalkBack semantics, content descriptions, long-press copy and multi-code pick, and entrance stagger, read item by item against the design cards: all 13 radio rows carry their semantics on the parent row, all 10 switches have a name, all 10 icon buttons have a label, 6 long-press selection areas, multi-code pick with a 48dp touch box and a 36dp green disc; 0 real problems found.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero production changes: all four faces check out in place — the v1.0.243 radio / switch fixes, the five v1.0.219 fixes, the five v1.0.183 fixes, and the v1.0.118 freeze and pick-layer fixes, each re-read with no drift; two observations go into the design card for the user to decide: the note dialog's text field carries only a placeholder, and the history row's long press has no custom label.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Twelfth batch, first version: v1.0.298 accessibility review shipped; the table guard is back to >= (1297), and the exact pin is reserved for the closing version v1.0.300.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 299 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1297 keys; all 2091 tests pass with no regressions",
            enSections[0].lines[3]
        )
        for (section in current.sections) {
            assertTrue(tr(section.title, trad) in AppStrings.TABLE)
            for (line in section.lines) {
                assertTrue("v1.0.298 line is not a table key: $line", line in AppStrings.TABLE)
            }
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed). .298 is current, so it is
        // not in previous() — but the filter is written anyway,
        // so this loop keeps passing when the next version
        // lands (.252 lesson, applied here from the start).
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.298" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.298 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
        // The .297 entry's counts stay pinned at its own version.
        val prev = Changelog.ENTRIES.first { it.version == "1.0.297" }
        assertTrue(prev.sections[0].lines[3].contains("298 條"))
        assertTrue(prev.sections[0].lines[3].contains("1293 條"))
        assertTrue(prev.sections[0].lines[3].contains("2083 例"))
        // The .233 entry's counts stay pinned at its own version.
        val scan = Changelog.ENTRIES.first { it.version == "1.0.233" }
        assertTrue(scan.sections[0].lines[3].contains("234 條"))
        assertTrue(scan.sections[0].lines[3].contains("1031 條"))
        assertTrue(scan.sections[0].lines[3].contains("1352 例"))
    }

    @Test
    fun entry298ThirdLineIsUnique() {
        val third = Changelog.ENTRIES.first { it.version == "1.0.298" }
            .sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.298" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.298 line 3 duplicates ${entry.version}",
                other == third
            )
        }
    }

    @Test
    fun entry297RenderingNailUnchanged() {
        val prev = Changelog.ENTRIES.first { it.version == "1.0.297" }
        val line = prev.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 298 條"))
        assertTrue(line.contains("譯表 1293 條"))
        assertTrue(line.contains("全量測試 2083 例"))
        assertTrue(prev.sections[0].lines[0].startsWith("M3E 第三十一版"))
        // The batch's three versions are pinned as a set, so a
        // roll that rewrites one leg shows up here.
        val leg296 = Changelog.ENTRIES.first { it.version == "1.0.296" }
        assertTrue(leg296.sections[0].lines[3].contains("297 條"))
        assertTrue(leg296.sections[0].lines[3].contains("1289 條"))
        assertTrue(leg296.sections[0].lines[3].contains("2075 例"))
        val leg295 = Changelog.ENTRIES.first { it.version == "1.0.295" }
        assertTrue(leg295.sections[0].lines[3].contains("296 條"))
        assertTrue(leg295.sections[0].lines[3].contains("1285 條"))
        assertTrue(leg295.sections[0].lines[3].contains("2060 例"))
    }

    // ---------- accessibility faces, JVM-reachable part ----------

    @Test
    fun a11yLabelsAreRealTableKeys() {
        // Every label the review read on the four faces must be a
        // real table key, or TalkBack would read the raw key text
        // in the wrong language. Keys are the traditional forms;
        // the spot checks below pin all three renderings.
        val keys = listOf(
            // Switch names (.118 / .219 / .243 F2).
            "批量生成", "中心放 App 圖標", "加密（需要密碼）",
            "置頂這條記錄", "連續掃描", "掃描縮放",
            // Code cards (.183) and scan page.
            "生成的 QR 碼，點按放大查看", "生成的條碼，點按放大查看",
            "放大查看碼圖", "相機預覽畫面", "定格畫面",
            "確認", "點畫面其他地方取消",
            "這張圖裡找到 %s 個碼，點一個標記看它的結果",
            "本批已掃", "刪除這一條", "返回", "打開最近一條",
            "掃描成功", "太暗了，開手電筒看得更清", "開啟",
            // Marker templates (.118) and the delete-template label.
            "第 %s 個碼，共 %s 個，%s", "這個碼，%s", "%s，已選",
            "刪除模板「%s」",
            // Dialog title + empty states.
            "備註", "寫一句這條記錄是幹嘛的", "點圖可放大查看",
            "還沒有記錄", "沒有符合條件的記錄",
            "還沒有收藏，點歷史記錄裡的星標就能收進來",
            "今天還沒有記錄"
        )
        assertEquals(32, keys.size)
        for (key in keys) {
            assertTrue("a11y label is not a table key: $key", key in AppStrings.TABLE)
        }
        // Spot checks in all three languages (values read off the
        // table, not from memory — and simplified may equal
        // traditional, e.g. 批量生成 / 返回 / 取消, .243 lesson).
        assertEquals("批量生成", tr("批量生成", simp))
        assertEquals("Batch generate", tr("批量生成", en))
        assertEquals("扫描缩放", tr("掃描縮放", simp))
        assertEquals("Scan zoom", tr("掃描縮放", en))
        assertEquals("确认", tr("確認", simp))
        assertEquals("Confirm", tr("確認", en))
        assertEquals("本批已扫", tr("本批已掃", simp))
        assertEquals("Scanned in this batch", tr("本批已掃", en))
        assertEquals("生成的 QR 码，点按放大查看", tr("生成的 QR 碼，點按放大查看", simp))
        assertEquals("The QR code you made — tap to enlarge", tr("生成的 QR 碼，點按放大查看", en))
        assertEquals("放大查看码图", tr("放大查看碼圖", simp))
        assertEquals("Tap to enlarge the code", tr("放大查看碼圖", en))
        assertEquals("相机预览画面", tr("相機預覽畫面", simp))
        assertEquals("Camera preview", tr("相機預覽畫面", en))
        assertEquals("定格画面", tr("定格畫面", simp))
        assertEquals("Frozen frame", tr("定格畫面", en))
        assertEquals("点画面其他地方取消", tr("點畫面其他地方取消", simp))
        assertEquals("Tap elsewhere on the screen to cancel", tr("點畫面其他地方取消", en))
        assertEquals("删除模板「%s」", tr("刪除模板「%s」", simp))
        assertEquals("Delete template \"%s\"", tr("刪除模板「%s」", en))
        assertEquals("还没有记录", tr("還沒有記錄", simp))
        assertEquals("No records yet", tr("還沒有記錄", en))
    }

    @Test
    fun markerLabelsReadInThreeLanguages() {
        // The per-code marker wording the freeze layer and the
        // multi-code pick layer read out (.118): single / multi /
        // selected, in all three languages.
        assertEquals(
            "第 1 個碼，共 3 個，QR 碼",
            FreezeGeometry.markerContentDescription(0, 3, "QR 碼", false, trad)
        )
        assertEquals(
            "第 1 個碼，共 3 個，QR 碼，已選",
            FreezeGeometry.markerContentDescription(0, 3, "QR 碼", true, trad)
        )
        assertEquals(
            "這個碼，QR 碼",
            FreezeGeometry.markerContentDescription(0, 1, "QR 碼", false, trad)
        )
        assertEquals(
            "這個碼，QR 碼，已選",
            FreezeGeometry.markerContentDescription(0, 1, "QR 碼", true, trad)
        )
        assertEquals(
            "第 2 个码，共 3 个，QR 码",
            FreezeGeometry.markerContentDescription(1, 3, "QR 码", false, simp)
        )
        assertEquals(
            "第 2 个码，共 3 个，QR 码，已选",
            FreezeGeometry.markerContentDescription(1, 3, "QR 码", true, simp)
        )
        assertEquals(
            "Code 1 of 3, QR code",
            FreezeGeometry.markerContentDescription(0, 3, "QR code", false, en)
        )
        assertEquals(
            "Code 1 of 3, QR code, selected",
            FreezeGeometry.markerContentDescription(0, 3, "QR code", true, en)
        )
        assertEquals(
            "This code, QR code",
            FreezeGeometry.markerContentDescription(0, 1, "QR code", false, en)
        )
        assertEquals(
            "This code, QR code, selected",
            FreezeGeometry.markerContentDescription(0, 1, "QR code", true, en)
        )
    }

    @Test
    fun guide25AndFaq16StillHold() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
    }
}
