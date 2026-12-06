package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.ClipboardLogic
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.287 — M3E twenty-first version, result-page deep re-check.
 * Second version of the eighth M3E batch.
 *
 * Pins the one thing this version does: the result page is
 * re-checked face by face — the eleven category cards, the
 * payment banner and auto-open, the login explainer entry, the
 * medical card, the action grid, long-press selection copy, the
 * image card, the http confirmation gate, pin/note in bare form,
 * M3E presentation and trilingual copy, each read against the
 * code — and exactly one real issue is found and fixed: in
 * Expressive, the URL branch's raw-text card and its
 * protocol/host breakdown card went straight into the same
 * entrance Box, so the later card covered the earlier one and
 * every parseable URL result lost its raw card. The fix wraps
 * that branch in a Column (12dp between rows) and touches
 * nothing else: the classic page is byte-identical to remote
 * .286. The source-level pins (the untouched classic layout,
 * the one production change, the eleven entrance blocks, the
 * collapse-proof helper, the three SelectionContainers, the
 * bare pin/note call sites) live in hidden/i18n287_audit.py
 * as source checks; this file pins everything the JVM suite
 * can reach: the changelog, the table, the classifiers behind
 * the page and the result page's copy. The .286 nail stays at
 * its published numbers — a roll must never rewrite an old
 * entry's own words.
 *
 * Eighth batch (.287): >= guard (1253), non-closing version.
 */
class M3EResultAuditTest {

    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    @Test
    fun changelog288Continuous() {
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
    fun tableHasAtLeast1253Keys() {
        // 1249 (v1.0.286) + 4 new v1.0.287 keys: the four new
        // changelog lines. The "M3E" section title and the
        // signature line are reused keys, so they add nothing.
        // Eighth batch (.287): >= guard (1253), non-closing
        // version.
        assertTrue(AppStrings.TABLE.size >= 1253)
    }

    @Test
    fun entry287RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.287" }
        assertEquals("M3E", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("M3E 第二十一版：结果页深度复查"))
        assertTrue(simpSections[0].lines[1].startsWith("真问题 1 处：Expressive 下网址分支的原文卡"))
        assertTrue(simpSections[0].lines[2].startsWith("除该修复外零生产改动"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 288 条"))
        assertTrue(simpSections[0].lines[4].startsWith("签名不变"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertTrue(enSections[0].lines[0].startsWith("M3E, twenty-first version"))
        assertTrue(enSections[0].lines[1].startsWith("1 real issue: in Expressive"))
        assertTrue(enSections[0].lines[2].startsWith("Zero production changes apart from that fix"))
        assertTrue(enSections[0].lines[3].startsWith("The update history runs 288 entries"))
        assertTrue(enSections[0].lines[4].startsWith("The signature is unchanged"))
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.287 line is not a table key: $line", line in AppStrings.TABLE)
        }
        assertTrue("M3E" in AppStrings.TABLE)
    }

    @Test
    fun entry287ThirdLineIsUnique() {
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // key would swallow one of the two lines). Filter by
        // version, not by drop(1): previous() is ENTRIES.drop(1),
        // so once a newer version ships this entry would land in
        // previous() and a drop(1) loop would match itself
        // (.252 lesson).
        val current = Changelog.ENTRIES.first { it.version == "1.0.287" }
        val third = current.sections[0].lines[2]
        for (older in Changelog.ENTRIES.filter { it.version != "1.0.287" }) {
            val olderThird = older.sections[0].lines.getOrNull(2)
            assertFalse("third line collides with ${older.version}", olderThird == third)
        }
    }

    @Test
    fun entry286RenderingNailUnchanged() {
        // The v1.0.286 nail stays at its published numbers
        // (287 / 1249 / 1998) — a roll must never rewrite an old
        // entry's own words.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.286" }
        val line = entry.sections[0].lines[3]
        assertTrue(line.startsWith("更新記錄 1.0.0 至本版共 287 條"))
        assertTrue(line.contains("譯表 1249 條"))
        assertTrue(line.contains("全量測試 1998 例"))
        assertTrue(entry.sections[0].lines[0].startsWith("M3E 第二十版"))
    }

    @Test
    fun resultPageCopyKeysStillTranslated() {
        // The result-page re-check changes no copy: its
        // user-facing strings stay the same table keys in all
        // three languages, so no label was renamed or dropped.
        // Values are read off the table, not from memory.
        // Page title and category type words.
        assertEquals("扫描结果", tr("掃描結果", simp))
        assertEquals("Scan result", tr("掃描結果", en))
        assertEquals("网址", tr("網址", simp))
        assertEquals("Link", tr("網址", en))
        assertEquals("登录授权码", tr("登錄授權碼", simp))
        assertEquals("Login authorisation code", tr("登錄授權碼", en))
        // Payment banner: three kinds, three buttons.
        assertEquals("微信收款码", tr("微信收款碼", simp))
        assertEquals("WeChat payment code", tr("微信收款碼", en))
        assertEquals("支付宝收款码", tr("支付寶收款碼", simp))
        assertEquals("Alipay payment code", tr("支付寶收款碼", en))
        assertEquals("云闪付收款码", tr("雲閃付收款碼", simp))
        assertEquals("UnionPay payment code", tr("雲閃付收款碼", en))
        assertEquals("用支付宝付款", tr("用支付寶付款", simp))
        assertEquals("Pay with Alipay", tr("用支付寶付款", en))
        assertEquals("打开微信", tr("打開微信", simp))
        assertEquals("Open WeChat", tr("打開微信", en))
        assertEquals("打开云闪付", tr("打開雲閃付", simp))
        assertEquals("Open UnionPay", tr("打開雲閃付", en))
        // Medical card: two titles, five field names.
        assertEquals("这是药品追溯码", tr("這是藥品追溯碼", simp))
        assertEquals("This is a drug traceability code", tr("這是藥品追溯碼", en))
        assertEquals("这是医疗器械 UDI（GS1）", tr("這是醫療器械 UDI（GS1）", simp))
        assertEquals("This is a medical-device UDI (GS1)", tr("這是醫療器械 UDI（GS1）", en))
        assertEquals("产品编号（GTIN）", tr("產品編號（GTIN）", simp))
        assertEquals("Product number (GTIN)", tr("產品編號（GTIN）", en))
        assertEquals("批号", tr("批號", simp))
        assertEquals("Batch number", tr("批號", en))
        assertEquals("序列号", tr("序列號", simp))
        assertEquals("Serial number", tr("序列號", en))
        assertEquals("有效期", tr("有效期", simp))
        assertEquals("Valid until", tr("有效期", en))
        assertEquals("生产日期", tr("生產日期", simp))
        assertEquals("Production date", tr("生產日期", en))
        // GS1 rows.
        assertEquals("条码注册地", tr("條碼註冊地", simp))
        assertEquals("Barcode registered in", tr("條碼註冊地", en))
        assertEquals("条码种类", tr("條碼種類", simp))
        assertEquals("Barcode type", tr("條碼種類", en))
        assertEquals("校验位", tr("校驗位", simp))
        assertEquals("Check digit", tr("校驗位", en))
        // http confirmation gate.
        assertEquals("打开网址", tr("打開網址", simp))
        assertEquals("Open link", tr("打開網址", en))
        assertEquals("打开这个网址？", tr("打開這個網址？", simp))
        assertEquals("Open this link?", tr("打開這個網址？", en))
        assertEquals("这是未加密连接（http），内容在传输途中可能被别人看到。", tr("這是未加密連接（http），內容在傳輸途中可能被別人看到。", simp))
        assertEquals("This is an unencrypted connection (http) — what you send could be seen on the way.", tr("這是未加密連接（http），內容在傳輸途中可能被別人看到。", en))
        assertEquals("未加密连接", tr("未加密連接", simp))
        assertEquals("Unencrypted connection", tr("未加密連接", en))
        assertEquals("照样打开", tr("照樣打開", simp))
        assertEquals("Open anyway", tr("照樣打開", en))
        assertEquals("取消", tr("取消", simp))
        assertEquals("Cancel", tr("取消", en))
        // Primary and secondary actions.
        assertEquals("复制", tr("複製", simp))
        assertEquals("Copy", tr("複製", en))
        assertEquals("连接这个 WiFi", tr("連接這個 WiFi", simp))
        assertEquals("Connect to this Wi-Fi", tr("連接這個 WiFi", en))
        assertEquals("存到联系人", tr("存到聯繫人", simp))
        assertEquals("Save to contacts", tr("存到聯繫人", en))
        assertEquals("再扫一个", tr("再掃一個", simp))
        assertEquals("Scan another", tr("再掃一個", en))
        assertEquals("复制全部", tr("複製全部", simp))
        assertEquals("Copy all", tr("複製全部", en))
        assertEquals("分享", tr("分享", simp))
        assertEquals("Share", tr("分享", en))
        assertEquals("生成同款码", tr("生成同款碼", simp))
        assertEquals("Generate the same code", tr("生成同款碼", en))
        assertEquals("存成图片卡", tr("存成圖片卡", simp))
        assertEquals("Save as image card", tr("存成圖片卡", en))
        assertEquals("分享图片卡", tr("分享圖片卡", simp))
        assertEquals("Share as image card", tr("分享圖片卡", en))
        assertEquals("已复制", tr("已複製", simp))
        assertEquals("Copied", tr("已複製", en))
        // Section titles.
        assertEquals("扫描资讯", tr("掃描資訊", simp))
        assertEquals("Scan info", tr("掃描資訊", en))
        assertEquals("分行复制", tr("分行複製", simp))
        assertEquals("Copy line by line", tr("分行複製", en))
        assertEquals("这条记录", tr("這條記錄", simp))
        assertEquals("This entry", tr("這條記錄", en))
        // The classifiers behind the page, pinned at the JVM
        // level so a detection regression fails here first.
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("wxp://f2f0randompaycode123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx08169abc123def")
        )
        val emvBody = "00020115186222021234567890125802CN6304"
        val emv = emvBody + "%04X".format(PaymentCodeLogic.crc16Ccitt(emvBody))
        assertEquals(PaymentCodeLogic.Kind.UNIONPAY, PaymentCodeLogic.detect(emv))
        val badCrc = emv.dropLast(1) + if (emv.last() == '0') "1" else "0"
        assertNull(PaymentCodeLogic.detect(badCrc))
        assertNull(PaymentCodeLogic.detect("https://example.com/pay"))
        assertTrue(MedicalCodeLogic.isDrugTrace("81234567890123456789", "CODE_128"))
        assertFalse(MedicalCodeLogic.isDrugTrace("81234567890123456789", "QR_CODE"))
        assertFalse(MedicalCodeLogic.isDrugTrace("8123456789012345678", "CODE_128"))
        val udi = MedicalCodeLogic.parseGs1Udi("01697123456789071726013110LOT123", "QR_CODE")
        assertEquals("69712345678907", udi?.gtin)
        assertEquals("LOT123", udi?.lot)
        assertEquals("260131", udi?.expiry)
        assertEquals("2026-01-31", MedicalCodeLogic.gs1DateDisplay("260131"))
        assertNull(MedicalCodeLogic.detectKind("01697123456789071726013110LOT123", "DATA_BAR"))
        assertEquals("微信", LoginAuthLogic.detect("https://login.weixin.qq.com/qrcode/AbCdEf123"))
        assertEquals(9, LoginAuthLogic.PLATFORM_NAMES.size)
        assertEquals("Tuxun", FriendCodeLogic.parseIdentifier("tuxunchat://user/Tuxun"))
        assertFalse(FriendCodeLogic.isFriendCode("https://example.com/tuxunchat"))
        assertTrue(
            shouldAutoOpenUrl(
                "https://example.com",
                ScanContent.Url("https://example.com", "https://example.com")
            )
        )
        assertFalse(
            shouldAutoOpenUrl(
                "https://qr.alipay.com/fkx08169abc123def",
                ScanContent.Url(
                    "https://qr.alipay.com/fkx08169abc123def",
                    "https://qr.alipay.com/fkx08169abc123def"
                )
            )
        )
        assertEquals(
            "https://example.com",
            ShareTextLogic.textFor(
                ScanContent.Url("https://example.com", "https://example.com")
            )
        )
        assertTrue(
            ClipboardLogic.isSensitive(
                ScanContent.Wifi("WIFI:S:Home;P:secret;T:WPA;;", "Home", "secret", "WPA", false)
            )
        )
        assertFalse(
            ClipboardLogic.isSensitive(
                ScanContent.Wifi("WIFI:S:Open;T:nopass;;", "Open", null, "nopass", false)
            )
        )
        assertEquals("已核對", Gs1CheckDigit.cardValue("EAN_13", "6923450657713"))
        assertEquals(
            "對不上，可能是誤讀（正確應為 3）",
            Gs1CheckDigit.cardValue("EAN_13", "6923450657714")
        )
        assertTrue(classifyContent("https://example.com", "QR_CODE") is ScanContent.Url)
        assertTrue(classifyContent("81234567890123456789", "CODE_128") is ScanContent.PlainText)
    }
}
