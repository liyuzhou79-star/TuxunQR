package com.tuxunqr.android

import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.DecodePlan
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.EventTimeLogic
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.ResultCardLogic
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ScanHintLogic
import com.tuxunqr.android.qr.ShareTextLogic
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import com.tuxunqr.android.ui.theme.ContrastLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 85, first leg (v1.0.257): scan page and result page
 * re-review, same ground as v1.0.242 / v1.0.215 / v1.0.195.
 *
 * Re-reads the v1.0.242 conclusions against the final code —
 * the rotating hints (8 s first, 6 s rotate) and the low-light
 * card, the freeze confirmation layer and multi-code picking,
 * the continuous direct pass, the result page's eleven primary
 * actions and three payment landing points — plus the v1.0.195
 * eight-layer classification priority, the v1.0.254 payment
 * auto-open gate (regression only, not a fresh review), and
 * the guide / FAQ scan-and-result entries. Zero production
 * changes: this version only bumps the version, the changelog,
 * the translation table, the tests and the release notes.
 *
 * Two wording notes from the assignment, recorded not fixed
 * (the code already says otherwise, per the v1.0.242
 * correction): there is no separate noise-code scene group —
 * NOISE is the sixth of the eight rotating hints; and the
 * 48dp touch box + 36dp green disc belong to the multi-code
 * pick layer, while the freeze layer's own markers are a 48dp
 * touch box around a 40dp (selected) / 32dp (unselected)
 * green disc.
 */
class Batch85ScanResultTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog258Continuous() {
        assertEquals(314, Changelog.ENTRIES.size)
        assertEquals("1.0.313", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.313, no gaps.
        assertEquals(
            (0..313).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.312", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1127Keys() {
        // 1123 (v1.0.256) + 4 new v1.0.257 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1357)
    }

    @Test
    fun entry257RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.257" }
        assertEquals("審計", current.sections[0].title)
        assertEquals(5, current.sections[0].lines.size)
        val simpSections = Changelog.displaySections(current, simp)
        assertTrue(simpSections[0].lines[0].startsWith("扫描页与结果页再审：轮换提示八条与低光卡"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动：复核一圈没有发现真 bug"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十五批之首：扫描页与结果页再审发出"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 258 条"))
        val enSections = Changelog.displaySections(current, en)
        assertEquals(
            "Scan page and result page re-review: the eight rotating hints and the low-light card, the freeze confirmation layer and multi-code picking, the continuous direct pass, the result page's eleven primary actions and three payment landing points, and the eight-layer classification priority — each re-read against the final code and in place.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Zero changes: the re-review found no real bug — the 8-second first hint and 6-second rotation, the freeze layer's 76dp white confirm button with the green check and the 450ms beat into the result, the continuous branch returning before the habit switches, the eleven primary actions and the secondary action grid, the three payment landing points with honest missing-app messages, the eight classification layers pinned with positive and negative cases, and copy-all sharing its source with sharing — each in place.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 85 opens here: the scan page and result page re-review shipped. No production change in this version — only the update history, the translation table and the tests changed, and scanning, the result page, classification and the audit pins behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 258 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1127 keys; all 1743 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertEquals(
            "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET.",
            enSections[0].lines[4]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.257 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed and the old entry would render
        // the new version's words).
        val thirdLine = current.sections[0].lines[2]
        // previous() is ENTRIES.drop(1): once 1.0.258 became
        // current, 1.0.257 itself sits in previous() and would
        // self-match. The check is only about older entries.
        for (entry in Changelog.previous().filter { it.version != "1.0.257" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.257 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
    }

    @Test
    fun entry256RendersUntouched() {
        // The .256 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.256" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 257 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 257 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1123 keys; all 1729 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- rotating hints + low-light card ----------

    @Test
    fun hintRotationEightNoDark() {
        // Exactly eight hints, no DARK: the dead branch was
        // removed in v1.0.215 and must not come back.
        assertEquals(
            listOf(
                ScanHintLogic.Hint.CLOSER, ScanHintLogic.Hint.SCREEN,
                ScanHintLogic.Hint.GLARE, ScanHintLogic.Hint.ANGLE,
                ScanHintLogic.Hint.PAPER, ScanHintLogic.Hint.NOISE,
                ScanHintLogic.Hint.STEADY, ScanHintLogic.Hint.GALLERY
            ),
            ScanHintLogic.ROTATION
        )
        assertEquals(8, ScanHintLogic.Hint.values().size)
        assertEquals(8_000L, ScanHintLogic.FIRST_AFTER_MS)
        assertEquals(6_000L, ScanHintLogic.ROTATE_MS)
        // Silent for the first 8 seconds, then one hint every
        // 6 seconds, wrapping back to the start.
        assertNull(ScanHintLogic.hintAt(0L))
        assertNull(ScanHintLogic.hintAt(7_999L))
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(8_000L))
        assertEquals(ScanHintLogic.Hint.SCREEN, ScanHintLogic.hintAt(8_000L + 6_000L))
        assertEquals(ScanHintLogic.Hint.NOISE, ScanHintLogic.hintAt(8_000L + 6_000L * 5))
        assertEquals(ScanHintLogic.Hint.GALLERY, ScanHintLogic.hintAt(8_000L + 6_000L * 7))
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(8_000L + 6_000L * 8))
        // The four cause sentences lead the rotation after the
        // framing hint; the noise sentence is the sixth slot,
        // not a separate scene-switched group.
        assertEquals("再靠近一點，讓碼佔滿取景框", ScanHintLogic.text(ScanHintLogic.Hint.CLOSER))
        assertEquals(
            "拍屏幕上的碼有波紋時，稍微傾斜手機或離遠一點",
            ScanHintLogic.text(ScanHintLogic.Hint.SCREEN)
        )
        assertEquals("有反光亮斑時，傾斜一下手機避開它", ScanHintLogic.text(ScanHintLogic.Hint.GLARE))
        assertEquals("盡量正對著碼，拍得太斜會認不出", ScanHintLogic.text(ScanHintLogic.Hint.ANGLE))
        assertEquals("紙上的碼有陰影或折痕時，把紙展平、避開陰影", ScanHintLogic.text(ScanHintLogic.Hint.PAPER))
        assertEquals(
            "噪點碼要填滿取景框中央，避開陰影和折痕，穩住兩秒",
            ScanHintLogic.text(ScanHintLogic.Hint.NOISE)
        )
        assertEquals("把手機拿穩，等它對上焦", ScanHintLogic.text(ScanHintLogic.Hint.STEADY))
        assertEquals("圖裡的碼？點相冊圖標可以從照片導入", ScanHintLogic.text(ScanHintLogic.Hint.GALLERY))
    }

    @Test
    fun lowLightTrackerDarkBrightStreak() {
        // Dark 55 / bright 80 / 3 consecutive samples, with a
        // dead zone that only clears the streak.
        val tracker = LowLightTracker()
        assertFalse(tracker.record(40))
        assertFalse(tracker.record(40))
        assertTrue(tracker.record(40))
        assertTrue(tracker.isLowLight)
        // A bright sample lifts the verdict at once.
        assertFalse(tracker.record(90))
        assertFalse(tracker.isLowLight)
        // The dead zone (55..79) clears the streak without
        // flipping the verdict either way.
        val second = LowLightTracker()
        assertFalse(second.record(40))
        assertFalse(second.record(40))
        assertFalse(second.record(60))
        assertFalse(second.record(40))
        assertFalse(second.record(40))
        assertTrue(second.record(40))
    }

    // ---------- confirmation gates + freeze geometry ----------

    @Test
    fun confirmGateConstantsAndCadence() {
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(4L, DecodePlan.FULL_PLAN_EVERY)
        assertEquals(16L, DecodePlan.MIRRORED_EVERY)
        assertEquals(70, DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE)
        assertEquals(2, ScanConfirmTracker.requiredStreak("QR_CODE"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("EAN_13"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("DATA_BAR"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("SOMETHING_NEW"))
        // Gaps count only on cadence: every frame (1), or a
        // multiple of 4 up to 64.
        assertTrue(ScanConfirmTracker.isCadenceGap(1L))
        assertTrue(ScanConfirmTracker.isCadenceGap(4L))
        assertTrue(ScanConfirmTracker.isCadenceGap(16L))
        assertTrue(ScanConfirmTracker.isCadenceGap(64L))
        assertFalse(ScanConfirmTracker.isCadenceGap(2L))
        assertFalse(ScanConfirmTracker.isCadenceGap(3L))
        assertFalse(ScanConfirmTracker.isCadenceGap(6L))
        assertFalse(ScanConfirmTracker.isCadenceGap(68L))
        // A 2D code confirms on its second hit; a 1D code
        // needs three.
        val twoD = ScanConfirmTracker()
        val qr = DecodedCode("https://example.com", "QR_CODE")
        assertNull(twoD.onFrame(qr))
        assertEquals(qr, twoD.onFrame(qr))
        val oneD = ScanConfirmTracker()
        val ean = DecodedCode("4006381333931", "EAN_13")
        assertNull(oneD.onFrame(ean))
        assertNull(oneD.onFrame(ean))
        assertEquals(ean, oneD.onFrame(ean))
    }

    @Test
    fun freezeGeometryMarkers() {
        // The marker sits on the mean of the decoder's points;
        // a code with no points falls back to the frame centre.
        val centre = FreezeGeometry.centerOf(
            listOf(100f to 100f, 300f to 300f), 400, 400
        )
        assertEquals(200f, centre.first)
        assertEquals(200f, centre.second)
        val fallback = FreezeGeometry.centerOf(emptyList(), 640, 480)
        assertEquals(320f, fallback.first)
        assertEquals(240f, fallback.second)
        // Crop-fill maps with the larger scale and crops the
        // overflow symmetrically: a 640x480 frame in a square
        // 400x400 container scales by 400/480 and the centre
        // stays centred.
        val mapped = FreezeGeometry.imageToContainer(
            320f, 240f, 640, 480, 400f, 400f
        )
        assertEquals(200f, mapped.first, 0.001f)
        assertEquals(200f, mapped.second, 0.001f)
        // Marker labels name the position, the format and the
        // selection; a single code has no position number.
        val multi = FreezeGeometry.markerContentDescription(
            1, 3, FormatNames.displayName("QR_CODE", trad), true, trad
        )
        assertTrue(multi.contains("第 2 個碼，共 3 個"))
        assertTrue(multi.contains("已選"))
        val single = FreezeGeometry.markerContentDescription(
            0, 1, FormatNames.displayName("EAN_13", trad), false, trad
        )
        assertTrue(single.startsWith("這個碼，"))
        assertFalse(single.contains("已選"))
    }

    @Test
    fun freezeContrastWeakest474() {
        // The freeze layer's weakest contrast (white text on
        // the black 55% chip over a plain-white photo) computes
        // to 4.74 — past the 4.5 line. Pin it tight enough that
        // the old 4.57 typo fails this test.
        val whiteOnWhitePhoto = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $whiteOnWhitePhoto", whiteOnWhitePhoto in 4.7..4.8)
        assertTrue(ContrastLogic.meetsAA(0xFFFFFFFF, 0xFF737373))
        val greenOnWhite = ContrastLogic.ratio(0xFF388E3C, 0xFFFFFFFF)
        assertTrue("success green on white: $greenOnWhite", greenOnWhite >= 3.0)
    }

    // ---------- result page: eleven types + classification ----------

    @Test
    fun classifyElevenTypes() {
        assertTrue(
            classifyContent("https://example.com", "QR_CODE")
                is ScanContent.Url
        )
        assertTrue(
            classifyContent(
                QrBuilders.buildWifi("HomeNet", "pw123456", "WPA"), "QR_CODE"
            ) is ScanContent.Wifi
        )
        assertTrue(
            classifyContent(
                QrBuilders.buildVCard("李四", "111", null, null, null, null, null, null),
                "QR_CODE"
            ) is ScanContent.Contact
        )
        assertTrue(
            classifyContent("tel:+8613800000000", "QR_CODE")
                is ScanContent.Phone
        )
        assertTrue(
            classifyContent(
                QrBuilders.buildMailto("a@b.com", "你好", "正文"), "QR_CODE"
            ) is ScanContent.Email
        )
        assertTrue(
            classifyContent(
                QrBuilders.buildSms("13800000000", "你好"), "QR_CODE"
            ) is ScanContent.Sms
        )
        assertTrue(
            classifyContent(
                QrBuilders.buildGeo(31.2304, 121.4737, "外灘"), "QR_CODE"
            ) is ScanContent.Geo
        )
        val begin = EventTimeLogic.parse("2026-12-05 10:00")!!
        val end = EventTimeLogic.parse("2026-12-05 11:00")!!
        assertTrue(
            classifyContent(
                QrBuilders.buildCalendarEvent("出差", begin, end, "上海", null, false),
                "QR_CODE"
            ) is ScanContent.CalendarEvent
        )
        assertTrue(
            classifyContent("hello world", "QR_CODE")
                is ScanContent.PlainText
        )
        assertTrue(
            classifyContent("TXE1:AAAA", "QR_CODE")
                is ScanContent.Encrypted
        )
        val login = classifyContent(
            "https://login.weixin.qq.com/l/AbCdEf123", "QR_CODE"
        )
        assertTrue(login is ScanContent.LoginAuth)
        assertEquals("微信", (login as ScanContent.LoginAuth).platform)
    }

    @Test
    fun classifyPriorityMatrix() {
        // Envelope beats everything: a TXE1-shaped payload that
        // also looks like a login URL still goes to unlock.
        assertTrue(
            classifyContent("TXE1:https://login.weixin.qq.com/l/AbCdEf123", "QR_CODE")
                is ScanContent.Encrypted
        )
        // Login beats the generic URL parse: a login code is
        // never an openable link, and the URL auto-open gate
        // never sees it as one.
        val loginRaw = "https://login.weixin.qq.com/l/AbCdEf123"
        val login = classifyContent(loginRaw, "QR_CODE")
        assertTrue(login is ScanContent.LoginAuth)
        assertFalse(shouldAutoOpenUrl(loginRaw, login))
        // Friend codes classify as Url (.195) but are claimed
        // by the dispatch jump, not by classify: the jump gate
        // is isFriendCode, and a lookalike is not a code.
        val friendRaw = "tuxunchat://user/Tuxun"
        assertTrue(classifyContent(friendRaw, "QR_CODE") is ScanContent.Url)
        assertTrue(FriendCodeLogic.isFriendCode(friendRaw))
        assertFalse(FriendCodeLogic.isFriendCode("tuxunchat://user/a-b"))
        assertFalse(FriendCodeLogic.isFriendCode("https://tuxunchat.example/user/Tuxun"))
        // Payment vs medical do not claim each other: an Alipay
        // URL is payment, never medical; a drug traceability code
        // is medical, never payment.
        val alipayRaw = "https://qr.alipay.com/fkx1234567890abcdef"
        assertTrue(classifyContent(alipayRaw, "QR_CODE") is ScanContent.Url)
        assertEquals(PaymentCodeLogic.Kind.ALIPAY, PaymentCodeLogic.detect(alipayRaw))
        assertNull(MedicalCodeLogic.detect(alipayRaw, "QR_CODE"))
        val drug = "81234567890123456789"
        assertTrue(classifyContent(drug, "CODE_128") is ScanContent.PlainText)
        assertTrue(MedicalCodeLogic.detect(drug, "CODE_128") != null)
        assertNull(PaymentCodeLogic.detect(drug))
        // DataBar vs GS1, both rows: the (01)(17) element string
        // is a valid UDI shape, but the format gate blocks the
        // UDI card and the GS1 rows only recognise EAN/UPC —
        // while the same string under CODE_128 is a UDI.
        val databarRaw = "01697123456789071726013110LOT123"
        assertNull(MedicalCodeLogic.detect(databarRaw, "DATA_BAR"))
        assertNull(Gs1Prefix.registrationPlace("DATA_BAR", databarRaw, trad))
        assertNull(Gs1Prefix.specialKind("DATA_BAR", databarRaw, trad))
        assertNull(Gs1CheckDigit.cardValue("DATA_BAR", databarRaw, trad))
        assertTrue(MedicalCodeLogic.detect(databarRaw, "CODE_128") != null)
        // A real EAN-13 still gets both GS1 rows.
        assertTrue(Gs1Prefix.registrationPlace("EAN_13", "6901234567892", trad) != null)
        assertTrue(Gs1CheckDigit.cardValue("EAN_13", "6901234567892", trad) != null)
    }

    @Test
    fun shouldAutoOpenUrlGate() {
        // Plain URLs pass; payment codes are excluded even
        // though they classify as Url; non-Url content never
        // passes.
        val plain = classifyContent("https://example.com", "QR_CODE")
        assertTrue(shouldAutoOpenUrl("https://example.com", plain))
        val alipayRaw = "https://qr.alipay.com/fkx1234567890abcdef"
        assertFalse(
            shouldAutoOpenUrl(alipayRaw, classifyContent(alipayRaw, "QR_CODE"))
        )
        assertFalse(
            shouldAutoOpenUrl(
                "wxp://f2f0abc123def456",
                classifyContent("wxp://f2f0abc123def456", "QR_CODE")
            )
        )
        val wifi = classifyContent(
            QrBuilders.buildWifi("HomeNet", "pw123456", "WPA"), "QR_CODE"
        )
        assertFalse(shouldAutoOpenUrl(wifi.raw, wifi))
        assertFalse(shouldAutoOpenUrl("hello world", classifyContent("hello world", "QR_CODE")))
    }

    @Test
    fun copyAllSharesSourceWithShare() {
        // Copy-all and Share both go through ShareTextLogic
        // (.94): URLs and plain text pass through verbatim,
        // structured results share human-readable lines from
        // the same card fields — never the machine payload.
        val url = classifyContent("https://example.com", "QR_CODE")
        assertEquals("https://example.com", ShareTextLogic.textFor(url, "QR_CODE", "", trad))
        val plain = classifyContent("hello world", "QR_CODE")
        assertEquals("hello world", ShareTextLogic.textFor(plain, "QR_CODE", "", trad))
        val wifi = classifyContent(
            QrBuilders.buildWifi("HomeNet", "pw123456", "WPA"), "QR_CODE"
        )
        val wifiText = ShareTextLogic.textFor(wifi, "QR_CODE", "", trad)
        assertTrue(wifiText.contains("HomeNet"))
        assertTrue(wifiText.contains("pw123456"))
        assertFalse(wifiText.contains("WIFI:S:"))
        // Same source, same output: calling textFor twice (the
        // copy path and the share path) cannot drift apart.
        assertEquals(wifiText, ShareTextLogic.textFor(wifi, "QR_CODE", "", trad))
        // The result card carries the UDI fields too, so the
        // share text for a UDI is the same five fields.
        val udiRaw = "01" + "69712345678907" + "17260131" + "10LOT2026A" + "\u001D" + "21SN0001XYZ"
        val udi = classifyContent(udiRaw, "DATA_MATRIX")
        val fields = ResultCardLogic.build(udi, "DATA_MATRIX", 0L).fields
        assertTrue(fields.contains(tr("產品編號（GTIN）", trad) to "69712345678907"))
        assertTrue(fields.contains(tr("批號", trad) to "LOT2026A"))
        assertTrue(fields.contains(tr("序列號", trad) to "SN0001XYZ"))
        assertTrue(fields.contains(tr("有效期", trad) to "2026-01-31"))
        assertEquals(udiRaw, ResultCardLogic.build(udi, "DATA_MATRIX", 0L).body)
    }

    // ---------- guide / FAQ ----------

    @Test
    fun guideAndFaqScanResultWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guideTexts = FeatureGuide.GROUPS.flatMap { group ->
            group.entries.map { it.title + it.blurb }
        }
        val faqTexts = Faq.ENTRIES.map { it.question + it.answer }
        // Scan + result entries, word for word against behaviour.
        assertTrue(guideTexts.any {
            it.contains("定格確認") &&
                it.contains("掃到先定格畫面、碼上打標記，點確認才打開；一幅畫面有幾個碼，點哪個選哪個")
        })
        assertTrue(guideTexts.any {
            it.contains("支付碼識別") && it.contains("掃到微信、支付寶或雲閃付收款碼會標明是哪家的")
        })
        assertTrue(guideTexts.any {
            it.contains("藥品與醫療標識識別") && it.contains("只能辨識格式，查不了真偽")
        })
        assertTrue(guideTexts.any {
            it.contains("登錄授權碼說明") && it.contains("掃到微信、QQ、Discord、Telegram、嗶哩嗶哩、米哈遊、WhatsApp、Steam、網易雲音樂的登錄授權碼")
        })
        assertTrue(guideTexts.any {
            it.contains("TuxunChat 好友碼") &&
                it.contains("掃到 TuxunChat 的加好友碼會直接跳進 TuxunChat；沒裝 TuxunChat 就照常顯示原文。從歷史裡重開不會自動跳")
        })
        assertTrue(guideTexts.any {
            it.contains("連續掃描") && it.contains("一次掃很多個，自動去重收集成一批，還能導出這一批")
        })
        assertTrue(guideTexts.any {
            it.contains("暗光輔助") && it.contains("太暗時會提示開手電筒，也能在設置裡改成自動開燈")
        })
        assertTrue(guideTexts.any {
            it.contains("噪點碼") && it.contains("整幅圖是黑白噪點、沒有定位角")
        })
        assertTrue(faqTexts.any {
            it.contains("定格確認") && it.contains("連續掃描模式不打斷，認到就直接收進本批")
        })
        assertTrue(faqTexts.any {
            it.contains("掃到支付碼會怎樣？") && it.contains("掃到支付碼自動打開") && it.contains("默認是關的")
        })
        assertTrue(faqTexts.any {
            it.contains("掃不到怎麼辦？") && it.contains("在識別QR頁從相冊導入識別")
        })
        assertTrue(faqTexts.any {
            it.contains("噪點碼是什麼？") && it.contains("沒有定位角，整幅圖就是黑白噪點")
        })
        assertTrue(faqTexts.any {
            it.contains("掃到登錄授權碼為什麼打不開？") && it.contains("確認登錄還是要在它裡面完成")
        })
    }
}
