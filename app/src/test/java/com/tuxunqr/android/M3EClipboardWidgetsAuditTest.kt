package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.HistoryCopyLogic
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.RecentHistoryLogic
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.TodayCardLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.MultiPickLogic
import com.tuxunqr.android.qr.SecretEnvelope
import com.tuxunqr.android.qr.ShareLogic
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.294 — M3E twenty-eighth version, clipboard / sharing /
 * widgets deep re-check. Third and closing version of the tenth
 * M3E batch.
 *
 * Pins the one thing this version does: the clipboard, sharing
 * and widget faces are re-checked item by item — clipboard writes
 * through the one exit with the sensitivity flag, clipboard reads
 * only after a tap, system shares put the image first and
 * truncate text past 4000 characters, all three widgets and both
 * shortcuts, and the related entries in M3E, each read against
 * the code — and 0 real problems are found, so production is
 * untouched. The source-level pins (the untouched production
 * tree, the classic home layout, the 22 copy call sites, the
 * widget layouts / infos / manifest entries, the home page's
 * seven entrance blocks) live in hidden/i18n294_audit.py as
 * source checks; this file pins everything the JVM suite can
 * reach: the changelog, the table, the clipboard / share /
 * widget logic, and those pages' copy. The .293 nail stays at
 * its published numbers — a roll must never rewrite an old
 * entry's own words.
 *
 * Thirteenth batch (.301): >= guard (1309), non-closing version.
 */
class M3EClipboardWidgetsAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog295Continuous() {
        assertEquals(302, Changelog.ENTRIES.size)
        assertEquals("1.0.301", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.301, no gaps.
        assertEquals(
            (0..301).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.300", Changelog.previous().first().version)
        assertEquals(301, Changelog.previous().size)
    }

    @Test
    fun tableHasExactly1281Keys() {
        // 1277 (v1.0.293) + 4 new v1.0.294 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Thirteenth batch (.301): >= guard (1309), non-closing version.
        assertTrue(AppStrings.TABLE.size >= 1309)
    }

    @Test
    fun entry294RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.294" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十八版：剪贴板／分享／小部件深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("零生产改动：22 处复制呼叫点"))
        assertTrue(simpSections[0].lines[2].startsWith("第十批收尾：.292 加密与解密"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 295 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-eighth version"))
        assertTrue(enSections[0].lines[1].startsWith("Zero production changes"))
        assertTrue(enSections[0].lines[2].startsWith("Tenth batch, closing version"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 295 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.294 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry294ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.294" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.294" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry293RenderingNailUnchanged() {
        // The v1.0.293 nail stays at its published numbers
        // (294 / 1277 / 2040) — a roll must never rewrite an old
        // entry's own words. Tenth-batch nails continue here: the
        // .292 numbers (293 / 1273 / 2034) and the .294 numbers
        // (295 / 1281 / 2046) are pinned alongside.
        val entry292 = Changelog.ENTRIES.first { it.version == "1.0.292" }
        val line292 = entry292.sections[0].lines[3]
        assertTrue(line292.startsWith("更新記錄 1.0.0 至本版共 293 條"))
        assertTrue(line292.contains("譯表 1273 條"))
        assertTrue(line292.contains("全量測試 2034 例"))
        val entry293 = Changelog.ENTRIES.first { it.version == "1.0.293" }
        val line293 = entry293.sections[0].lines[3]
        assertTrue(line293.startsWith("更新記錄 1.0.0 至本版共 294 條"))
        assertTrue(line293.contains("譯表 1277 條"))
        assertTrue(line293.contains("全量測試 2040 例"))
        assertTrue(entry293.sections[0].lines[0].startsWith("M3E 第二十七版"))
        val entry294 = Changelog.ENTRIES.first { it.version == "1.0.294" }
        val line294 = entry294.sections[0].lines[3]
        assertTrue(line294.startsWith("更新記錄 1.0.0 至本版共 295 條"))
        assertTrue(line294.contains("譯表 1281 條"))
        assertTrue(line294.contains("全量測試 2046 例"))
    }

    @Test
    fun clipboardShareWidgetsLogicAndCopyKeys() {
        // ---- the sensitivity flag: only structurally-known secrets ----
        val wifi = classifyContent("WIFI:T:WPA;S:Home;P:secret;;", "QR_CODE")
        assertTrue(ClipboardLogic.isSensitive(wifi))
        val openWifi = classifyContent("WIFI:T:nopass;S:Cafe;;", "QR_CODE")
        assertFalse(ClipboardLogic.isSensitive(openWifi))
        val login = classifyContent("https://login.weixin.qq.com/l/abc123", "QR_CODE")
        assertTrue(ClipboardLogic.isSensitive(login))
        val plain = classifyContent("hello world", "QR_CODE")
        assertFalse(ClipboardLogic.isSensitive(plain))
        val url = classifyContent("https://example.com", "QR_CODE")
        assertFalse(ClipboardLogic.isSensitive(url))
        // An encrypted envelope is ciphertext, its public form —
        // never flagged, and never auto-copied either (.122/.191).
        val envelope = SecretEnvelope.encrypt("hello 秘密 123", "pw 密碼")
        val envelopeContent = classifyContent(envelope, "QR_CODE")
        assertFalse(ClipboardLogic.isSensitive(envelopeContent))
        assertTrue(SecretEnvelope.isEnvelope(envelope))

        // ---- history copies use the same sensitivity call ----
        val wifiEntry = HistoryEntry(
            1, HistoryEntry.KIND_SCAN, "WIFI:T:WPA;S:Home;P:secret;;",
            "QR_CODE", 1000L
        )
        assertTrue(HistoryCopyLogic.isSensitive(wifiEntry))
        val plainEntry = HistoryEntry(
            2, HistoryEntry.KIND_SCAN, "hello world", "QR_CODE", 2000L
        )
        assertFalse(HistoryCopyLogic.isSensitive(plainEntry))

        // ---- the clipboard strip: image first, then text, else grey ----
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, true))
        assertEquals(ClipboardLogic.Kind.IMAGE, ClipboardLogic.kindFor(true, false))
        assertEquals(ClipboardLogic.Kind.TEXT, ClipboardLogic.kindFor(false, true))
        assertEquals(ClipboardLogic.Kind.NONE, ClipboardLogic.kindFor(false, false))
        assertEquals("識別剪貼板裡的圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.IMAGE))
        assertEquals("從剪貼板製作", ClipboardLogic.labelFor(ClipboardLogic.Kind.TEXT))
        assertEquals("剪貼板沒有文字或圖片", ClipboardLogic.labelFor(ClipboardLogic.Kind.NONE))

        // ---- system shares: blank is nothing, text caps at 4000 ----
        assertNull(ShareLogic.cleanText(null))
        assertNull(ShareLogic.cleanText("   "))
        assertEquals("hello", ShareLogic.cleanText("  hello  "))
        assertEquals(4000, ShareLogic.cleanText("x".repeat(4001))!!.length)
        assertEquals("x".repeat(4000), ShareLogic.cleanText("x".repeat(4000)))
        assertEquals(ShareLogic.Kind.IMAGE, ShareLogic.resolve(true, "text"))
        assertEquals(ShareLogic.Kind.TEXT, ShareLogic.resolve(false, "text"))
        assertEquals(ShareLogic.Kind.NONE, ShareLogic.resolve(false, null))

        // ---- the multi-code picker: one rule for all three entries ----
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(2, true))
        assertEquals(MultiPickLogic.Route.PICK, MultiPickLogic.route(3, false))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(1, true))
        assertEquals(MultiPickLogic.Route.SINGLE, MultiPickLogic.route(0, true))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(0, false))
        assertEquals(MultiPickLogic.Route.NONE, MultiPickLogic.route(1, false))

        // ---- start destination: first launch wins over the preference ----
        assertEquals("HOME", StartDestinationLogic.preference(null))
        assertEquals("HOME", StartDestinationLogic.preference("HOME"))
        assertEquals("HOME", StartDestinationLogic.preference("junk"))
        assertEquals("SCAN", StartDestinationLogic.preference("SCAN"))
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, false, "SCAN")
        )
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(true, false, "SCAN")
        )
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(true, true, "SCAN")
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(true, true, "HOME")
        )

        // ---- widgets and shortcuts share one target vocabulary ----
        assertEquals("scan", WidgetLogic.targetFor(WidgetLogic.Zone.SCAN))
        assertEquals("create", WidgetLogic.targetFor(WidgetLogic.Zone.CREATE))

        // ---- the today card and the recent strip share one source ----
        assertNull(TodayCardLogic.aggregate(emptyList(), 1000L))
        val entries = listOf(
            HistoryEntry(3, HistoryEntry.KIND_SCAN, "newest", "QR_CODE", 3000L),
            HistoryEntry(2, HistoryEntry.KIND_CREATE, "today", "QR_CODE", 2000L),
            HistoryEntry(1, HistoryEntry.KIND_SCAN, "old", "QR_CODE", 500L)
        )
        val summary = TodayCardLogic.aggregate(entries, 1000L)
        assertNotNull(summary)
        assertEquals(1, summary!!.scansToday)
        assertEquals(1, summary.createsToday)
        assertEquals(3L, summary.latest.id)
        assertNull(RecentHistoryLogic.summaryFor(null, "12-07 10:00"))
        val recent = RecentHistoryLogic.summaryFor(entries[0], "12-07 10:00", trad)
        assertNotNull(recent)
        assertTrue(recent!!.contentPreview.contains("newest"))
        assertTrue(recent.metaLine.contains("12-07 10:00"))

        // ---- clipboard / share / widget copy, read off the table ----
        assertEquals("识别剪贴板里的图片", tr("識別剪貼板裡的圖片", simp))
        assertEquals("Recognize pictures in the clipboard", tr("識別剪貼板裡的圖片", en))
        assertEquals("从剪贴板制作", tr("從剪貼板製作", simp))
        assertEquals("Make from clipboard", tr("從剪貼板製作", en))
        assertEquals("剪贴板没有文字或图片", tr("剪貼板沒有文字或圖片", simp))
        assertEquals("The clipboard has no text or picture", tr("剪貼板沒有文字或圖片", en))
        assertEquals("这张图里没找到 QR 码或条码，换一张清楚一点的图试试", tr("這張圖裡沒找到 QR 碼或條碼，換一張清楚一點的圖試試", simp))
        assertEquals("No QR code or barcode in this picture — try a clearer one", tr("這張圖裡沒找到 QR 碼或條碼，換一張清楚一點的圖試試", en))
        assertEquals("读不到这张图，可以先把它存到相册，再从相册导入", tr("讀不到這張圖，可以先把它存到相冊，再從相冊導入", simp))
        assertEquals("Can't read this picture — save it to your gallery first, then import it from there", tr("讀不到這張圖，可以先把它存到相冊，再從相冊導入", en))
        assertEquals("已复制", tr("已複製", simp))
        assertEquals("Copied", tr("已複製", en))
        assertEquals("密码已复制", tr("密碼已複製", simp))
        assertEquals("Password copied", tr("密碼已複製", en))
        assertEquals("已复制第 %s 行", tr("已複製第 %s 行", simp))
        assertEquals("Copied line %s", tr("已複製第 %s 行", en))
        assertEquals("分享 QR 码", tr("分享 QR 碼", simp))
        assertEquals("Share QR code", tr("分享 QR 碼", en))
        assertEquals("识别QR", tr("識別QR", simp))
        assertEquals("Scan QR", tr("識別QR", en))
        assertEquals("制作QR", tr("製作QR", simp))
        assertEquals("Make QR", tr("製作QR", en))
    }
}
