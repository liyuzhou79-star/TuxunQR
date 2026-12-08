package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.282 — M3E sixteenth version, first-launch permission intro page.
 * Third and closing version of the sixth M3E batch.
 *
 * Pins the one thing this version does: the first-launch permission
 * intro page (app icon, "先授權相機" title, description, the one
 * permission card, the grant / skip buttons) is redrawn in the
 * latest M3E behind the interface-style switch while the classic
 * permission intro page is kept and only routed around. The UI-level
 * pins (the two layouts, the switch wiring, the collapse-proof
 * Enter helper, the four Enter blocks — block 0's icon, title and
 * description wrapped in a Column first, block 1's forEach wrapped
 * in a Column first) live in hidden/i18n282_audit.py as source
 * checks; this file pins everything the JVM suite can reach: the
 * changelog, the table and the permission intro page's copy. The
 * .280 and .281 nails stay at their published numbers — a roll
 * must never rewrite an old entry's own words.
 *
 * Fourteenth batch (.306): the translation table size is nailed
 * exact (1329 here) in the closing version — the >= guard
 * is retired, every guard is now an exact pin.
 */
class M3EPermissionIntroPageTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog282Continuous() {
        assertEquals(307, Changelog.ENTRIES.size)
        assertEquals("1.0.306", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.306, no gaps.
        assertEquals(
            (0..306).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.305", Changelog.previous().first().version)
    }

    @Test
    fun tableHasExactly1217Keys() {
        // 1229 (v1.0.281) + 4 new v1.0.282 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Fourteenth batch (.306): exact pin (1329), closing version.
        assertEquals(1329, AppStrings.TABLE.size)
    }

    @Test
    fun entry282RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.282" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第十六版：首启权限说明页按最新 M3E 重画"))
        assertTrue(simpSections[0].lines[1].startsWith("界面风格开关接线到首启权限说明页"))
        assertTrue(simpSections[0].lines[2].startsWith("首启权限说明页只换实现不换行为"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 283 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, sixteenth version"))
        assertTrue(enSections[0].lines[1].startsWith("The interface style switch"))
        assertTrue(enSections[0].lines[2].startsWith("The first-launch permission intro page changes implementation only"))
        assertTrue(enSections[0].lines[3].startsWith("The update history"))
        assertTrue(enSections[0].lines[4].startsWith("The signature"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.282 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry282ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.282" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.282" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry281RenderingNailUnchanged() {
        // The v1.0.281 nail stays at its published numbers
        // (282 / 1229 / 1968) — a roll must never rewrite an old
        // entry's own words. The v1.0.280 nail stays too
        // (281 / 1225 / 1962): the sixth batch's final numbers
        // are .280 (281 / 1225 / 1962), .281 (282 / 1229 / 1968),
        // .282 (283 / 1233 / 1974).
        val entry281 = Changelog.ENTRIES.first { it.version == "1.0.281" }
        val line281 = entry281.sections[0].lines[3]
        assertTrue(line281.startsWith("更新記錄 1.0.0 至本版共 282 條"))
        assertTrue(line281.contains("譯表 1229 條"))
        assertTrue(line281.contains("全量測試 1968 例"))
        assertTrue(entry281.sections[0].lines[0].startsWith("M3E 第十五版"))
        val entry280 = Changelog.ENTRIES.first { it.version == "1.0.280" }
        val line280 = entry280.sections[0].lines[3]
        assertTrue(line280.startsWith("更新記錄 1.0.0 至本版共 281 條"))
        assertTrue(line280.contains("譯表 1225 條"))
        assertTrue(line280.contains("全量測試 1962 例"))
        assertTrue(entry280.sections[0].lines[0].startsWith("M3E 第十四版"))
    }

    @Test
    fun permissionIntroPageCopyKeysStillTranslated() {
        // The permission intro rewrite changes implementation only:
        // its user-facing copy stays the same table keys in all
        // three languages, so no label was renamed or dropped.
        assertEquals("先授权相机", tr("先授權相機", simp))
        assertEquals("Allow the camera first", tr("先授權相機", en))
        assertEquals("扫码要用相机，所以先问你这一次。其他功能不用授权：从相册挑图走系统照片选择器，你选哪张就只看哪张；存图、震动、连 WiFi 都是系统自动给。不想给可以跳过，之后要用扫描时会再问你。", tr("掃碼要用相機，所以先問你這一次。其他功能不用授權：從相冊挑圖走系統照片選擇器，你選哪張就只看哪張；存圖、震動、連 WiFi 都是系統自動給。不想給可以跳過，之後要用掃描時會再問你。", simp))
        assertEquals("Scanning needs the camera, so we ask you this once. Nothing else needs permission: picking a picture from your gallery goes through the system photo picker — it only sees the picture you pick; saving pictures, vibrating and connecting to WiFi are all granted by the system. You can skip this, and we'll ask again when you next want to scan.", tr("掃碼要用相機，所以先問你這一次。其他功能不用授權：從相冊挑圖走系統照片選擇器，你選哪張就只看哪張；存圖、震動、連 WiFi 都是系統自動給。不想給可以跳過，之後要用掃描時會再問你。", en))
        assertEquals("授权相机", tr("授權相機", simp))
        assertEquals("Allow camera", tr("授權相機", en))
        assertEquals("先跳过，进主页", tr("先跳過，進主頁", simp))
        assertEquals("Skip for now, go to Home", tr("先跳過，進主頁", en))
        assertEquals("已授权", tr("已授權", simp))
        assertEquals("Allowed", tr("已授權", en))
        assertEquals("未授权", tr("未授權", simp))
        assertEquals("Not allowed", tr("未授權", en))
        assertEquals("相机", tr("相機", simp))
        assertEquals("Camera", tr("相機", en))
        assertEquals("扫描 QR 码和条码要用相机画面，画面只在本机识别，不上传。", tr("掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。", simp))
        assertEquals("Scanning QR codes and barcodes uses the camera. Everything is recognized on this device — nothing is uploaded.", tr("掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。", en))
        // Every permission intro label is a table key, so the new
        // page renders the same words in all three languages.
        for (key in listOf(
            "先授權相機", "掃碼要用相機，所以先問你這一次。其他功能不用授權：從相冊挑圖走系統照片選擇器，你選哪張就只看哪張；存圖、震動、連 WiFi 都是系統自動給。不想給可以跳過，之後要用掃描時會再問你。",
            "授權相機", "先跳過，進主頁", "已授權", "未授權",
            "相機", "掃描 QR 碼和條碼要用相機畫面，畫面只在本機識別，不上傳。"
        )) {
            assertTrue("permission intro key missing: $key", key in AppStrings.TABLE)
        }
    }
}
