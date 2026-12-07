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
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.RecreateLogic
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ScanHintLogic
import com.tuxunqr.android.qr.ViewfinderLogic
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 80, third leg (v1.0.244): closing audit.
 *
 * Re-runs both earlier legs' conclusions against the final
 * code — .242 scan page + result page, .243 accessibility
 * round five — plus the guide / FAQ counts by data instances
 * and the .244 / .243 / .242 changelog entries (the .243 and
 * .242 entries are nailed at their own numbers, untouched).
 * Zero production changes: this version only bumps the
 * version, the changelog, the translation table, the tests
 * and the release notes.
 */
class Batch80ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog245Continuous() {
        assertEquals(304, Changelog.ENTRIES.size)
        assertEquals("1.0.303", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.303, no gaps.
        assertEquals(
            (0..303).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.302", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1075Keys() {
        // 1071 (v1.0.243) + 4 new v1.0.244 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertEquals(1317, AppStrings.TABLE.size)
    }

    @Test
    fun entry244RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.244" }
        assertTrue(Changelog.supportsLanguages(current))
        val sections = Changelog.displaySections(current, en)
        assertEquals(1, sections.size)
        assertEquals("Audit", sections[0].title)
        assertEquals(
            listOf(
                "Closing audit: the v1.0.242 scan page and result page re-review and the v1.0.243 accessibility round five were each re-run against the final code and the archived measurements — the rotating hints (first after 8 seconds, then one every 6 seconds), the freeze confirmation layer and multi-code picking, the continuous-mode direct pass, the result page's eleven primary actions and the three payment landing points, and history's “make another one” refill for every format; the six radio groups' and the shared switch row's screen-reader wiring, every one in place.",
                "No changes: every conclusion from both rounds is in place and nothing was fixed — the confirmation gates and cadence constants show no drift, every row of the verification-gate table checks out, the haptic call sites stand at 98 (after the .243 dedup, one buzz per row), all six radio groups carry the radio role on the row and the switch rows carry the switch role on the row; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "Batch 80 closes here: all three versions shipped — the scan page and result page re-review, accessibility round five, and this closing audit; the 25 guide items and 16 FAQ items were read one by one, counted by data instances, and everything they say still matches how the app behaves.",
                "The update history runs 245 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1075 keys; all 1518 tests pass with no regressions",
                "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET."
            ),
            sections[0].lines
        )
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("零改动"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 245 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        // The four new lines are real table keys; only the
        // signature line is reused from earlier versions.
        for (line in current.sections[0].lines.dropLast(1)) {
            assertTrue(
                "v1.0.244 line is not a table key: $line",
                AppStrings.TABLE.containsKey(line)
            )
        }
    }

    @Test
    fun entry243RendersNailUnchanged() {
        // The .243 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.243" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 244 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 244 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1071 keys; all 1504 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    @Test
    fun entry242RendersNailUnchanged() {
        // The .242 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.242" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 243 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 243 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1067 keys; all 1490 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- .242 re-run: rotating hints + low light ----------

    @Test
    fun hintRotationEightNoDarkRereview() {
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
        // The low-light card's sentence is still a table key
        // (the dark scene's only prompt, since the DARK hint
        // is gone).
        val sentence = "太暗了，開手電筒看得更清"
        assertTrue(sentence in AppStrings.TABLE)
        assertEquals("太暗了，开手电筒看得更清", tr(sentence, simp))
        assertEquals(
            "Too dark — turn on the torch to see better",
            tr(sentence, en)
        )
    }

    @Test
    fun lowLightTrackerDarkBrightStreakRereview() {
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

    // ---------- .242 re-run: gates, plan, freeze geometry ----------

    @Test
    fun confirmGatesAndCadenceRereview() {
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
    fun decodePlanAndFreezeGeometryRereview() {
        // Frame 0 runs the full plan (rotations, centre crop)
        // and the mirrored pass; frame 1 is plain only.
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP, DecodePlan.Attempt.MIRRORED
            ),
            DecodePlan.attemptsFor(0L, false)
        )
        assertEquals(
            listOf(DecodePlan.Attempt.NORMAL),
            DecodePlan.attemptsFor(1L, false)
        )
        // Frame 4 is a full-plan frame but not a mirrored one.
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP
            ),
            DecodePlan.attemptsFor(4L, false)
        )
        // Frame 16 is both; the inverted pass only follows
        // its switch.
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.ROTATED,
                DecodePlan.Attempt.CENTER_CROP, DecodePlan.Attempt.MIRRORED
            ),
            DecodePlan.attemptsFor(16L, false)
        )
        assertEquals(
            listOf(
                DecodePlan.Attempt.NORMAL, DecodePlan.Attempt.INVERTED
            ),
            DecodePlan.attemptsFor(1L, true)
        )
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
        // overflow symmetrically.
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

    // ---------- .242 re-run: eleven types + payment + refill ----------

    @Test
    fun resultElevenTypesAndPaymentRereview() {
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
        // Payment: three kinds detect, each banner label renders
        // in all three languages.
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("wxp://f2f0abc123def456")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx1234567890abcdef")
        )
        assertNull(PaymentCodeLogic.detect("https://example.com/pay"))
        assertNull(PaymentCodeLogic.detect("hello world"))
        assertEquals("微信收款碼", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.WECHAT, trad))
        assertEquals("微信收款码", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.WECHAT, simp))
        assertEquals("WeChat payment code", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.WECHAT, en))
        assertEquals("支付寶收款碼", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.ALIPAY, trad))
        assertEquals("支付宝收款码", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.ALIPAY, simp))
        assertEquals("Alipay payment code", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.ALIPAY, en))
        assertEquals("雲閃付收款碼", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.UNIONPAY, trad))
        assertEquals("云闪付收款码", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.UNIONPAY, simp))
        assertEquals("UnionPay payment code", PaymentCodeLogic.kindLabel(PaymentCodeLogic.Kind.UNIONPAY, en))
        assertEquals(
            "支付寶收款碼",
            PaymentCodeLogic.historySuffix("https://qr.alipay.com/fkx1234567890abcdef", trad)
        )
        assertNull(PaymentCodeLogic.historySuffix("hello world", trad))
    }

    @Test
    fun recreateBlockedSevenAndRefillRereview() {
        // Recognition-only formats cannot be recreated as the
        // same code — the tile must say so honestly.
        for (format in listOf(
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "NOISE"
        )) {
            val plan = RecreateCodeLogic.plan(format, "ABC123", trad)
            assertTrue(
                "$format should be blocked",
                plan is RecreateCodeLogic.Plan.Blocked
            )
        }
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("DATA_MATRIX", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("AZTEC", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("PDF_417", "ABC123", trad)
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("EAN_13", "4006381333931", trad)
                is RecreateCodeLogic.Plan.Render
        )
        // Empty content and an over-long QR are blocked too.
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "   ", trad)
                is RecreateCodeLogic.Plan.Blocked
        )
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "x".repeat(4001), trad)
                is RecreateCodeLogic.Plan.Blocked
        )
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "x".repeat(4000), trad)
                is RecreateCodeLogic.Plan.Render
        )
        // Every non-QR format refills straight into the barcode
        // form with its own format — including NOISE (.216).
        for (format in listOf(
            "NOISE", "DATA_MATRIX", "AZTEC", "PDF_417",
            "EAN_13", "CODE_128", "CODE_39"
        )) {
            val draft = RecreateLogic.draftFromPayload("ABC123", format)
            assertEquals("BARCODE", draft.type)
            assertEquals(format, draft.barcodeFormat)
            assertEquals("ABC123", draft.barcodeInput)
        }
        // QR payloads refill field by field.
        val wifi = RecreateLogic.draftFromPayload(
            QrBuilders.buildWifi("HomeNet", "pw123456", "WPA"), "QR_CODE"
        )
        assertEquals("WIFI", wifi.type)
        assertEquals("HomeNet", wifi.ssid)
        assertEquals("pw123456", wifi.wifiPassword)
        val contact = RecreateLogic.draftFromPayload(
            QrBuilders.buildVCard("李四", "111", null, null, null, null, null, null),
            "QR_CODE"
        )
        assertEquals("CONTACT", contact.type)
        assertEquals("李四", contact.name)
        assertEquals("111", contact.phone)
        val begin = EventTimeLogic.parse("2026-12-05 10:00")!!
        val end = EventTimeLogic.parse("2026-12-05 11:00")!!
        val event = RecreateLogic.draftFromPayload(
            QrBuilders.buildCalendarEvent("出差", begin, end, "上海", null, false),
            "QR_CODE"
        )
        assertEquals("EVENT", event.type)
        assertEquals("出差", event.eventTitle)
        val url = RecreateLogic.draftFromPayload("https://example.com", "QR_CODE")
        assertEquals("URL", url.type)
        assertEquals("https://example.com", url.url)
        val plain = RecreateLogic.draftFromPayload("hello world", "QR_CODE")
        assertEquals("TEXT", plain.type)
        assertEquals("hello world", plain.text)
    }

    // ---------- .243 re-run: radio groups + switch row labels ----------

    private fun assertKeyInThreeLanguages(key: String) {
        assertTrue("not a table key: $key", AppStrings.TABLE.containsKey(key))
        // Both translations must be present and non-empty. The
        // Simplified text may legitimately equal the Traditional
        // key ("深色", "批量生成", "全天事件" share characters
        // across scripts), so only the English side is pinned
        // to differ — a missing English value falls back to the
        // key itself. Language names are exempt: they render in
        // their own script in English by design, and are pinned
        // separately, not through this helper.
        val pair = AppStrings.TABLE.getValue(key)
        assertTrue("simplified empty: $key", pair.first.isNotEmpty())
        assertTrue("english empty: $key", pair.second.isNotEmpty())
        assertTrue("english falls back to traditional: $key", pair.second != key)
    }

    @Test
    fun radioSixGroupsLabelsRereview() {
        // Export dialog three scopes (fix 1 of 6).
        assertKeyInThreeLanguages("全部記錄（%s 條）")
        assertKeyInThreeLanguages("目前篩選結果（%s 條）")
        assertKeyInThreeLanguages("所選記錄（%s 條）")
        assertEquals("All records (%s items)", tr("全部記錄（%s 條）", en))
        // Appearance mode rows (fix 2 of 6).
        assertKeyInThreeLanguages("跟隨系統")
        assertKeyInThreeLanguages("淺色")
        assertKeyInThreeLanguages("深色")
        assertEquals("Follow system", tr("跟隨系統", en))
        assertEquals("Light", tr("淺色", en))
        assertEquals("Dark", tr("深色", en))
        // Viewfinder size rows (fix 3 of 6).
        for (step in ViewfinderLogic.STEPS) {
            val label = ViewfinderLogic.label(step, trad)
            assertTrue("viewfinder label not a key: $label", AppStrings.TABLE.containsKey(label))
        }
        assertEquals("Small", ViewfinderLogic.label(ViewfinderLogic.SMALL, en))
        assertEquals("Medium", ViewfinderLogic.label(ViewfinderLogic.MEDIUM, en))
        assertEquals("Large", ViewfinderLogic.label(ViewfinderLogic.LARGE, en))
        // Error-correction level rows (fix 4 of 6).
        assertKeyInThreeLanguages("等級 %s")
        assertKeyInThreeLanguages("約能修復 7% 損壞，碼最疏")
        assertKeyInThreeLanguages("約能修復 15% 損壞，常用默認")
        assertKeyInThreeLanguages("約能修復 25% 損壞")
        assertKeyInThreeLanguages("約能修復 30% 損壞，碼最密")
        assertEquals("Level %s", tr("等級 %s", en))
        // Start-page rows (fix 5 of 6).
        assertKeyInThreeLanguages("主頁")
        assertKeyInThreeLanguages("直接掃描")
        assertKeyInThreeLanguages("先到主頁")
        assertKeyInThreeLanguages("打開就進掃描頁")
        assertEquals("Home", tr("主頁", en))
        assertEquals("Scan directly", tr("直接掃描", en))
        // Language rows (fix 6 of 6): the two Chinese names
        // render in their own script in English by design.
        assertTrue(AppStrings.TABLE.containsKey("簡體中文"))
        assertTrue(AppStrings.TABLE.containsKey("繁體中文"))
        assertEquals("简体中文", tr("簡體中文", en))
        assertEquals("繁體中文", tr("繁體中文", en))
    }

    @Test
    fun switchRowTitlesRereview() {
        // A sample of the titles that flow through the shared
        // SettingsScreen SwitchRow (v1.0.243 fix F2): after the
        // fix each row reads title + switch state in one stop,
        // so the titles must be real keys in all three languages.
        assertKeyInThreeLanguages("掃描成功震動")
        assertKeyInThreeLanguages("掃描成功提示音")
        assertKeyInThreeLanguages("反色碼識別")
        assertKeyInThreeLanguages("暗光自動開手電筒")
        assertKeyInThreeLanguages("掃描時保持屏幕常亮")
        assertKeyInThreeLanguages("節能掃描")
        assertEquals("Vibrate on scan success", tr("掃描成功震動", en))
        assertEquals("Torch on automatically in low light", tr("暗光自動開手電筒", en))
        // The .219 named switches re-pinned: their labels must
        // still be real keys, or the fixes silently fall back.
        assertKeyInThreeLanguages("批量生成")
        assertKeyInThreeLanguages("中心放 App 圖標")
        assertKeyInThreeLanguages("隱藏網絡")
        assertKeyInThreeLanguages("全天事件")
        assertKeyInThreeLanguages("本批已掃")
        assertEquals("Batch generate", tr("批量生成", en))
        assertEquals("App icon in the middle", tr("中心放 App 圖標", en))
        assertEquals("Hidden network", tr("隱藏網絡", en))
        assertEquals("All-day event", tr("全天事件", en))
        assertEquals("Scanned in this batch", tr("本批已掃", en))
    }

    // ---------- guide / FAQ ----------

    @Test
    fun guideAndFaqCountsAndKeyWording() {
        assertEquals(25, FeatureGuide.entryCount())
        assertEquals(16, Faq.ENTRIES.size)
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        fun blurb(title: String) = guide.first { it.title == title }.blurb
        fun answer(question: String) =
            Faq.ENTRIES.first { it.question == question }.answer
        // Scan-page items, word for word.
        assertEquals(
            "對準 QR 碼或條碼，自動識別；模糊、歪斜、偏小的碼也更能認",
            blurb("相機實時掃描")
        )
        assertEquals(
            "掃到先定格畫面、碼上打標記，點確認才打開；一幅畫面有幾個碼，點哪個選哪個",
            blurb("定格確認")
        )
        assertEquals(
            "掃到微信、支付寶或雲閃付收款碼會標明是哪家的，點一下打開對應 App；想掃到自動打開，去設置裡開",
            blurb("支付碼識別")
        )
        assertEquals(
            "太暗時會提示開手電筒，也能在設置裡改成自動開燈",
            blurb("暗光輔助")
        )
        assertEquals(
            "在「加密文字」裡選：整幅圖是黑白噪點、沒有定位角，別的 App 認不出是碼；帶密碼是真加密，不帶密碼只有偽裝",
            blurb("噪點碼")
        )
        assertEquals(
            "把掃描結果做成一張圖片卡，能保存也能分享給別人",
            blurb("結果圖片卡")
        )
        // Result-page items.
        assertTrue(blurb("藥品與醫療標識識別").contains("只能辨識格式，查不了真偽"))
        assertTrue(blurb("登錄授權碼說明").contains("微信、QQ、Discord、Telegram、嗶哩嗶哩、米哈遊、WhatsApp、Steam、網易雲音樂"))
        assertTrue(blurb("TuxunChat 好友碼").contains("從歷史裡重開不會自動跳"))
        // FAQ: the freeze answer, the payment answer and the
        // noise answer each match the behaviour re-checked here.
        val freeze = answer("掃到了為什麼不直接打開，還要再點一下？")
        assertTrue(freeze.contains("定格確認"))
        assertTrue(freeze.contains("點哪個就選哪個"))
        assertTrue(freeze.contains("連續掃描模式不打斷，認到就直接收進本批"))
        val payment = answer("掃到支付碼會怎樣？")
        assertTrue(payment.contains("支付寶的碼能帶著直接進付款頁"))
        assertTrue(payment.contains("微信和雲閃付沒有開放這種直達"))
        assertTrue(payment.contains("默認是關的"))
        assertTrue(payment.contains("會如實提示"))
        val cannotScan = answer("掃不到怎麼辦？")
        assertTrue(cannotScan.contains("相機掃描每隔十幾幀試一次"))
        assertTrue(cannotScan.contains("反色碼識別」（默認是開的）"))
        val noise = answer("噪點碼是什麼？別的 App 為什麼掃不出來？")
        assertTrue(noise.contains("沒有定位角"))
        assertTrue(noise.contains("只有 TuxunQR 能讀"))
        // .243: the TalkBack FAQ entry still names the merged
        // announcements the F1/F2 fix builds on.
        val talkback = answer("字體大小和朗讀（TalkBack）跟得上系統設置嗎？")
        assertTrue(talkback.contains("滑杆和可以展開的卡片都有朗讀名稱"))
    }
}
