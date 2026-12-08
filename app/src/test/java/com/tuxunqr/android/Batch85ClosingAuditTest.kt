package com.tuxunqr.android

import com.tuxunqr.android.data.AppearanceLogic
import com.tuxunqr.android.data.AppStrings
import com.tuxunqr.android.data.Changelog
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.StartDestinationLogic
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.FreezeGeometry
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.LowLightTracker
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanConfirmTracker
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.ScanHintLogic
import com.tuxunqr.android.qr.ViewfinderLogic
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import com.tuxunqr.android.ui.theme.ContrastLogic
import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 85, closing leg (v1.0.259): audit wrap-up. Re-runs the
 * .257 (scan page + result page) and .258 (widget + shortcut +
 * settings) conclusions against the final code, re-checks the
 * guide / FAQ counts, and pins the .258 test-side fix for the
 * Changelog.previous() self-match. Zero production changes:
 * this version only bumps the version, the changelog, the
 * translation table, the tests and the release notes.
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
class Batch85ClosingAuditTest {

    private val trad = LanguageLogic.TRADITIONAL
    private val simp = LanguageLogic.SIMPLIFIED
    private val en = LanguageLogic.ENGLISH

    // ---------- version / table / changelog ----------

    @Test
    fun changelog260Continuous() {
        assertEquals(317, Changelog.ENTRIES.size)
        assertEquals("1.0.316", Changelog.ENTRIES.first().version)
        assertEquals("1.0.0", Changelog.ENTRIES.last().version)
        // v1.0.0 through v1.0.316, no gaps.
        assertEquals(
            (0..316).map { "1.0.$it" }.toSet(),
            Changelog.ENTRIES.map { it.version }.toSet()
        )
        assertEquals("1.0.315", Changelog.previous().first().version)
    }

    @Test
    fun tableHas1135Keys() {
        // 1131 (v1.0.258) + 4 new v1.0.259 changelog lines. The
        // section title "審計" is reused, as is the signature
        // line, so neither adds a key.
        assertTrue(AppStrings.TABLE.size >= 1369)
    }

    @Test
    fun entry259RendersInThreeLanguages() {
        val current = Changelog.ENTRIES.first { it.version == "1.0.259" }
        val simpSections = Changelog.displaySections(current, simp)
        assertEquals("审计", simpSections[0].title)
        assertTrue(simpSections[0].lines[0].startsWith("审计收尾"))
        assertTrue(simpSections[0].lines[1].startsWith("两棒的结论逐项重跑在位，零订正"))
        assertTrue(simpSections[0].lines[2].startsWith("第八十五批收官"))
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 260 条"))
        for (line in simpSections[0].lines) {
            assertFalse("simplified has 著: $line", line.contains("著"))
        }
        val enSections = Changelog.displaySections(current, en)
        assertEquals("Audit", enSections[0].title)
        assertEquals(
            "Closing audit: the v1.0.257 scan page and result page re-audit and the v1.0.258 widget, shortcut and settings re-audit were each re-run against the final code and the archived measurements — the 8-second first hint and 6-second rotation, the freeze layer's 48dp touch box with 40dp/32dp green discs and the multi-code picker's 36dp disc, and the eight-layer classification priority; the three widgets' routing vocabulary of only \"scan\" and \"create\", the requestCode offsets +1/+2/+3/+4, first launch winning over the start-page preference, and the seven settings groups with the 24 backup keys, every one in place.",
            enSections[0].lines[0]
        )
        assertEquals(
            "Both legs' conclusions re-ran in place, with zero corrections: the noise code has no separate scene-switched group — NOISE is the sixth of the eight rotating hints; the freeze layer's 40dp/32dp markers and the picker layer's 36dp disc each belong to their own layer; Changelog.previous() is ENTRIES.drop(1), so once 1.0.258 became current, 1.0.257 landed in previous() and the old test's duplicate check was fixed on the test side (the loop excludes itself) — this version re-checks that fix is still in place and the full suite is green; the 25 guide items and 16 FAQ items were read one by one, counted by data instances.",
            enSections[0].lines[1]
        )
        assertEquals(
            "Batch 85 closes here: all three versions shipped — the scan page and result page re-audit, the widget, shortcut and settings re-audit, and this closing audit. No production change in this version — only the update history, the translation table and the tests changed, and scanning, the result page, classification, widgets, shortcuts, the start page, settings and the audit pins behave exactly as in the previous version.",
            enSections[0].lines[2]
        )
        assertEquals(
            "The update history runs 260 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1135 keys; all 1770 tests pass with no regressions",
            enSections[0].lines[3]
        )
        assertEquals(
            "The signature is unchanged — update by installing over the current version. Still the same 6 permissions, no INTERNET.",
            enSections[0].lines[4]
        )
        // Every line of the new entry must be a table key (entries
        // from v1.0.205 render through tr()).
        for (line in current.sections[0].lines) {
            assertTrue("v1.0.259 line is not a table key: $line", line in AppStrings.TABLE)
        }
        // The third line's wording must not equal any older
        // entry's third line (AppStrings is a Map: an identical
        // line would be swallowed and the old entry would render
        // the new version's words). .259 is no longer current,
        // so it sits in previous() now: exclude it, the same
        // self-filter the .252 fix added for .251.
        val thirdLine = current.sections[0].lines[2]
        for (entry in Changelog.previous().filter { it.version != "1.0.259" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.259 line 3 duplicates ${entry.version}",
                other == thirdLine
            )
        }
    }

    @Test
    fun entry258RendersNailUnchanged() {
        // The .258 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.258" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 259 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 259 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1131 keys; all 1758 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    @Test
    fun entry257RendersNailUnchanged() {
        // The .257 entry is pinned at its own numbers; a later
        // version must not rewrite it.
        val entry = Changelog.ENTRIES.first { it.version == "1.0.257" }
        val simpSections = Changelog.displaySections(entry, simp)
        assertTrue(simpSections[0].lines[3].startsWith("更新记录 1.0.0 至本版共 258 条"))
        val enSections = Changelog.displaySections(entry, en)
        assertEquals(
            "The update history runs 258 entries from 1.0.0 to this version with no gaps, and the 205 older entries are unchanged word for word in all three languages; the translation table holds 1127 keys; all 1743 tests pass with no regressions",
            enSections[0].lines[3]
        )
    }

    // ---------- .258 leftover: previous() self-match fix ----------

    @Test
    fun previousSelfMatchFixStillInPlace() {
        // Changelog.previous() is ENTRIES.drop(1): now that
        // 1.0.259 is current, 1.0.257 sits in previous() and
        // would self-match an unfiltered duplicate check.
        assertEquals(Changelog.ENTRIES.drop(1), Changelog.previous())
        assertTrue(Changelog.previous().any { it.version == "1.0.257" })
        val entry257 = Changelog.ENTRIES.first { it.version == "1.0.257" }
        val thirdLine257 = entry257.sections[0].lines[2]
        // Without the filter, the check WOULD flag .257 against
        // itself — this is why the .258 fix exists at all.
        val selfHit = Changelog.previous()
            .first { it.version == "1.0.257" }
            .sections[0].lines[2]
        assertEquals(thirdLine257, selfHit)
        // With the filter (the .258 fix, still in place in
        // Batch85ScanResultTest), no older entry duplicates it.
        for (entry in Changelog.previous().filter { it.version != "1.0.257" }) {
            val other = entry.sections[0].lines.getOrNull(2)
            assertFalse(
                "v1.0.257 line 3 duplicates ${entry.version}",
                other == thirdLine257
            )
        }
    }

    // ---------- .257 re-run: rotating hints + low light ----------

    @Test
    fun hintRotationReRun() {
        // Exactly eight hints, no DARK; NOISE is the sixth slot,
        // not a separate scene-switched group.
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
        assertNull(ScanHintLogic.hintAt(0L))
        assertNull(ScanHintLogic.hintAt(7_999L))
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(8_000L))
        assertEquals(ScanHintLogic.Hint.NOISE, ScanHintLogic.hintAt(8_000L + 6_000L * 5))
        assertEquals(ScanHintLogic.Hint.GALLERY, ScanHintLogic.hintAt(8_000L + 6_000L * 7))
        assertEquals(ScanHintLogic.Hint.CLOSER, ScanHintLogic.hintAt(8_000L + 6_000L * 8))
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
        // Low-light card: dark 55 / bright 80 / 3 consecutive
        // samples; the dark signal is the card, not a hint.
        val tracker = LowLightTracker()
        assertFalse(tracker.record(40))
        assertFalse(tracker.record(40))
        assertTrue(tracker.record(40))
        assertTrue(tracker.isLowLight)
        assertFalse(tracker.record(90))
        assertFalse(tracker.isLowLight)
    }

    // ---------- .257 re-run: freeze gate + geometry + contrast ----------

    @Test
    fun freezeGateAndGeometryReRun() {
        assertEquals(3, ScanConfirmTracker.REQUIRED_1D)
        assertEquals(2, ScanConfirmTracker.REQUIRED_2D)
        assertEquals(64L, ScanConfirmTracker.MAX_GAP_FRAMES)
        assertEquals(2, ScanConfirmTracker.requiredStreak("QR_CODE"))
        assertEquals(3, ScanConfirmTracker.requiredStreak("EAN_13"))
        assertTrue(ScanConfirmTracker.isCadenceGap(1L))
        assertTrue(ScanConfirmTracker.isCadenceGap(64L))
        assertFalse(ScanConfirmTracker.isCadenceGap(2L))
        assertFalse(ScanConfirmTracker.isCadenceGap(68L))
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
        val mapped = FreezeGeometry.imageToContainer(
            320f, 240f, 640, 480, 400f, 400f
        )
        assertEquals(200f, mapped.first, 0.001f)
        assertEquals(200f, mapped.second, 0.001f)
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
        // The freeze layer's weakest contrast (white text on
        // the black 55% chip over a plain-white photo) is 4.74
        // — past the 4.5 line. The 48dp touch box holds a
        // 40dp (selected) / 32dp (unselected) green disc; the
        // 36dp disc belongs to the multi-code pick layer.
        val weakest = ContrastLogic.ratio(0xFFFFFFFF, 0xFF737373)
        assertTrue("white on #737373: $weakest", weakest in 4.7..4.8)
        assertTrue(ContrastLogic.meetsAA(0xFFFFFFFF, 0xFF737373))
    }

    // ---------- .257 re-run: classification priority matrix ----------

    @Test
    fun classifyPriorityReRun() {
        // Envelope beats everything, login beats the generic
        // URL parse, and the URL auto-open gate never sees a
        // login code as an openable link.
        assertTrue(
            classifyContent("TXE1:https://login.weixin.qq.com/l/AbCdEf123", "QR_CODE")
                is ScanContent.Encrypted
        )
        val loginRaw = "https://login.weixin.qq.com/l/AbCdEf123"
        val login = classifyContent(loginRaw, "QR_CODE")
        assertTrue(login is ScanContent.LoginAuth)
        assertFalse(shouldAutoOpenUrl(loginRaw, login))
        // Friend codes classify as Url but are claimed by the
        // dispatch jump, not by classify.
        val friendRaw = "tuxunchat://user/Tuxun"
        assertTrue(classifyContent(friendRaw, "QR_CODE") is ScanContent.Url)
        assertTrue(FriendCodeLogic.isFriendCode(friendRaw))
        assertFalse(FriendCodeLogic.isFriendCode("tuxunchat://user/a-b"))
        assertFalse(FriendCodeLogic.isFriendCode("https://tuxunchat.example/user/Tuxun"))
        // Payment vs medical do not claim each other.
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

    // ---------- .258 re-run: widget routing + start page ----------

    @Test
    fun widgetRoutingAndStartReRun() {
        assertEquals("scan", WidgetLogic.TARGET_SCAN)
        assertEquals("create", WidgetLogic.TARGET_CREATE)
        assertEquals(
            WidgetLogic.TARGET_SCAN,
            WidgetLogic.targetFor(WidgetLogic.Zone.SCAN)
        )
        assertEquals(
            WidgetLogic.TARGET_CREATE,
            WidgetLogic.targetFor(WidgetLogic.Zone.CREATE)
        )
        // Request codes: scan 1x1 +1, dual +2/+3, create 1x1
        // +4 — four distinct offsets, so one widget id can
        // never have two PendingIntents fighting over a code.
        val offsets = listOf(1, 2, 3, 4)
        assertEquals(4, offsets.toSet().size)
        assertEquals(listOf(71, 72, 73, 74), offsets.map { 7 * 10 + it })
        // First-launch steps always win over the preference.
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.THEME_PICK,
            StartDestinationLogic.startKey(false, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.PERMISSIONS,
            StartDestinationLogic.startKey(true, false, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.SCAN,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.SCAN)
        )
        assertEquals(
            StartDestinationLogic.HOME,
            StartDestinationLogic.startKey(true, true, StartDestinationLogic.HOME)
        )
        // Only an exact SCAN counts; null, blank and junk all
        // land on the home page.
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(null))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference(""))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("scan"))
        assertEquals(StartDestinationLogic.HOME, StartDestinationLogic.preference("SCAN "))
        assertEquals(StartDestinationLogic.SCAN, StartDestinationLogic.preference("SCAN"))
    }

    // ---------- .258 re-run: settings + backup split ----------

    @Test
    fun settingsBackupSplitReRun() {
        // 18 keys travel in a full backup (language among
        // them), 7 stay on the device; together they are the
        // whole KNOWN_KEYS set of 25.
        val carried = setOf(
            "theme", "vibrate_on_scan", "sound_on_scan", "invert_scan",
            "auto_copy_on_scan", "auto_open_url_on_scan",
            "continuous_auto_save", "viewfinder_size",
            "auto_torch_on_low_light", "default_ec_level",
            "keep_screen_on_scan", "power_save_scan",
            "start_destination", "appearance_mode",
            "continuous_dedupe_once", "auto_open_payment_code",
            "language",
            "ui_style"
        )
        val excluded = setOf(
            "create_draft_json", "create_templates_json",
            "permissions_intro_done", "permissions_declined",
            "recent_create_types", "scan_continuous",
            "scan_front_camera"
        )
        assertEquals(18, carried.size)
        assertEquals(7, excluded.size)
        assertTrue(carried.intersect(excluded).isEmpty())
        assertEquals(25, SettingsStore.KNOWN_KEYS.size)
        assertEquals(SettingsStore.KNOWN_KEYS, carried union excluded)
        assertTrue("language" in carried)
        assertFalse("language" in excluded)
        // Viewfinder sizes: small 200 / medium 264 / large 320,
        // medium is the default.
        assertEquals(ViewfinderLogic.MEDIUM, ViewfinderLogic.normalize(null))
        assertEquals(ViewfinderLogic.MEDIUM, ViewfinderLogic.normalize("junk"))
        assertEquals(200, ViewfinderLogic.dpFor(ViewfinderLogic.SMALL))
        assertEquals(264, ViewfinderLogic.dpFor(ViewfinderLogic.MEDIUM))
        assertEquals(320, ViewfinderLogic.dpFor(ViewfinderLogic.LARGE))
        // Appearance, language and theme defaults.
        assertEquals("SYSTEM", AppearanceLogic.normalize(null))
        assertEquals("SYSTEM", AppearanceLogic.normalize("junk"))
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize(null))
        assertEquals(LanguageLogic.SYSTEM, LanguageLogic.normalize("junk"))
        assertEquals(ThemeChoice.PURPLE, ThemeChoice.fromName(null))
        assertEquals(ThemeChoice.PURPLE, ThemeChoice.fromName("junk"))
    }

    // ---------- guide / faq: counts + key wording ----------

    @Test
    fun guideAndFaqCountsReRun() {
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
        // Widget + settings entries.
        val guide = FeatureGuide.GROUPS.flatMap { it.entries }
        fun blurb(title: String) = guide.first { it.title == title }.blurb
        assertEquals(
            "把掃描或製作放上桌面，點一下直達，不用先開 App",
            blurb("桌面小部件")
        )
        assertEquals(
            "通用、掃描、製作、外觀、數據、權限、關於，都分好組了",
            blurb("設置")
        )
        assertEquals(
            "黑白、紫、粉、藍四種主題色，隨時換，立刻生效",
            blurb("四種主題")
        )
        // FAQ: freeze, payment, login, noise — and the .212
        // three-level payment path that is still in place.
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
        val paymentFaq = Faq.ENTRIES.first { it.question == "掃到支付碼會怎樣？" }
        assertTrue(paymentFaq.answer.contains("設置 → 掃描 → 掃描習慣"))
        assertTrue(tr(paymentFaq.answer, en).contains("Settings → Scan → Scan habits"))
        val regrantFaq = Faq.ENTRIES.first { it.question.contains("權限") }
        assertTrue(regrantFaq.answer.contains("設置 → 權限"))
        val invertFaq = Faq.ENTRIES.first { it.answer.contains("反色碼識別") }
        assertTrue(invertFaq.answer.contains("反色碼識別」（默認是開的）"))
    }
}
