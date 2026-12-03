package com.tuxunqr.android

import com.tuxunqr.android.qr.ContactSaveLogic
import com.tuxunqr.android.qr.EditAsTextLogic
import com.tuxunqr.android.qr.FriendCodeLogic
import com.tuxunqr.android.qr.Gs1CheckDigit
import com.tuxunqr.android.qr.Gs1Prefix
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.RecreateCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 64, v1.0.195: the classification priority matrix,
 * re-audited pairwise after the layers added since the v1.0.126
 * audit — friend codes (.171), medical codes (.170/.172) and
 * DataBar in the request set (.173). The order, as implemented:
 *
 *   classifyContent: envelope -> login -> mailto -> structured
 *     -> URL (2D only) / PlainText
 *   dispatch (Screen.Result): friend-code jump (fresh decode
 *     only) -> login explain page -> normal result page
 *   ResultScreen: payment banner -> medical card -> GS1 rows
 *     (EAN/UPC only) -> type card + actions
 *
 * Every pair below is pinned with a positive and a negative
 * sample, so a later layer can never silently swallow an
 * earlier one, and a later layer can never sprout on a payload
 * that belongs to an earlier one.
 */
class Batch64ClassificationTest {

    // ---- Friend code vs every other layer -----------------------

    @Test
    fun friendCodeAgainstEveryLayer() {
        val usernameGen = "tuxunchat://user/Tuxun"
        val tchatIdGen = "tuxunchat://user/abc123"
        for (raw in listOf(usernameGen, tchatIdGen)) {
            assertTrue("$raw is a friend code", FriendCodeLogic.isFriendCode(raw))
            // Not a login code (scheme is tuxunchat, never http(s)).
            assertNull("$raw must not be login", LoginAuthLogic.detect(raw))
            // Not a payment code (no wxp/weixin scheme, no
            // alipay host, not EMV-shaped).
            assertNull("$raw must not be payment", PaymentCodeLogic.detect(raw))
            // Not a medical code (not 20 digits, not a GS1
            // element string).
            assertNull(
                "$raw must not be medical",
                MedicalCodeLogic.detect(raw, "QR_CODE")
            )
            // Not a product barcode: no GS1 rows may appear.
            assertNull(Gs1Prefix.registrationPlace("QR_CODE", raw))
            assertNull(Gs1Prefix.specialKind("QR_CODE", raw))
            assertNull(Gs1CheckDigit.cardValue("QR_CODE", raw))
            // Fallback shape when TuxunChat is not installed:
            // the ordinary result page as a URL (2D format), so
            // its primary action is "打開網址" and the jump is
            // retried honestly — never the login explain page.
            val content = classifyContent(raw, "QR_CODE")
            assertTrue(
                "$raw falls back to a Url page",
                content is ScanContent.Url
            )
            assertTrue(
                "$raw must not reach the explain page",
                content !is ScanContent.LoginAuth
            )
        }
    }

    @Test
    fun friendCodeLookalikesNeverParse() {
        val lookalikes = listOf(
            // https lookalike: wrong scheme entirely.
            "https://tuxunchat.example/user/Tuxun",
            // Upper-case scheme: the prefix match is exact.
            "TUXUNCHAT://user/Tuxun",
            // Extra path segment after the identifier.
            "tuxunchat://user/Tuxun/extra",
            // '-' is not in either identifier alphabet.
            "tuxunchat://user/ab-cd",
            // Underscore TChatID under three characters: too
            // short for a username, '_' fails the TChatID rule.
            "tuxunchat://user/a_",
            // Empty identifier.
            "tuxunchat://user/",
            // A space inside the identifier.
            "tuxunchat://user/ab cd"
        )
        for (raw in lookalikes) {
            assertTrue(
                "must not parse: $raw",
                !FriendCodeLogic.isFriendCode(raw)
            )
        }
        // And the underscore rule the other way: a 3+ char
        // underscore identifier IS a username-generation code.
        assertTrue(FriendCodeLogic.isFriendCode("tuxunchat://user/ab_cd"))
    }

    // ---- Medical vs every other layer ---------------------------

    @Test
    fun drugTraceAgainstEveryLayer() {
        val raw = "81234567890123456789"
        assertEquals(
            MedicalCodeLogic.Kind.DRUG_TRACE,
            MedicalCodeLogic.detectKind(raw, "CODE_128")
        )
        // Starts with 8, so it can never be UnionPay EMV
        // (which must start "000201" with field 00 = "01").
        assertTrue(!PaymentCodeLogic.isUnionPayEmv(raw))
        assertNull(PaymentCodeLogic.detect(raw))
        assertNull(LoginAuthLogic.detect(raw))
        // CODE_128 is not an EAN/UPC format: no GS1 rows.
        assertNull(Gs1Prefix.registrationPlace("CODE_128", raw))
        assertNull(Gs1Prefix.specialKind("CODE_128", raw))
        assertNull(Gs1CheckDigit.cardValue("CODE_128", raw))
        // Structured parse leaves it plain text: a bare digit
        // string is neither Wifi nor a URL.
        assertTrue(
            classifyContent(raw, "CODE_128") is ScanContent.PlainText
        )
        // Same digits carried by any other format are NOT a
        // drug code — the carrier is part of the claim.
        assertNull(MedicalCodeLogic.detectKind(raw, "QR_CODE"))
        assertNull(MedicalCodeLogic.detectKind(raw, "EAN_13"))
    }

    @Test
    fun udiAgainstEveryLayer() {
        // Bare element string, as a decoder returns it (FNC1
        // arrives as a GS separator, never as parentheses):
        // AI 01 + valid-check-digit GTIN + AI 17 + AI 10.
        val raw = "01697123456789071726013110LOT123"
        assertEquals(
            MedicalCodeLogic.Kind.GS1_UDI,
            MedicalCodeLogic.detectKind(raw, "QR_CODE")
        )
        assertNull(PaymentCodeLogic.detect(raw))
        assertNull(LoginAuthLogic.detect(raw))
        // A GS1 element string is not a product barcode: the
        // registration-place / check-digit rows stay out even
        // though the GTIN inside is a valid GS1 key.
        assertNull(Gs1Prefix.registrationPlace("QR_CODE", raw))
        assertNull(Gs1Prefix.specialKind("QR_CODE", raw))
        assertNull(Gs1CheckDigit.cardValue("QR_CODE", raw))
        assertTrue(
            classifyContent(raw, "QR_CODE") is ScanContent.PlainText
        )
        // Data Matrix is a UDI carrier too; EAN-13 is not.
        assertEquals(
            MedicalCodeLogic.Kind.GS1_UDI,
            MedicalCodeLogic.detectKind(raw, "DATA_MATRIX")
        )
        assertNull(MedicalCodeLogic.detectKind(raw, "EAN_13"))
    }

    @Test
    fun dataBarElementStringGetsNoMedicalCardAndNoGs1Rows() {
        // The batch 55–63 acceptance item: a DataBar (01)(17)
        // code must show neither a UDI card nor the GS1 rows.
        // The content below IS a valid UDI element string
        // (GTIN + expiry + lot) — only the format gate keeps
        // the card away.
        val raw = "01697123456789071726013110LOT123"
        for (format in listOf(
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
        )) {
            assertNull(
                "DataBar must not be UDI: $format",
                MedicalCodeLogic.detect(raw, format)
            )
            assertNull(Gs1Prefix.registrationPlace(format, raw))
            assertNull(Gs1Prefix.specialKind(format, raw))
            assertNull(Gs1CheckDigit.cardValue(format, raw))
            assertTrue(
                classifyContent(raw, format) is ScanContent.PlainText
            )
        }
    }

    // ---- DataBar vs GS1 rows ------------------------------------

    @Test
    fun dataBarNeverGetsGs1Rows() {
        val digits = listOf(
            "0102001234567893",
            "01123456789012",
            "02000000000006"
        )
        for (format in listOf(
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
        )) {
            for (raw in digits) {
                assertNull(
                    "no place row: $format $raw",
                    Gs1Prefix.registrationPlace(format, raw)
                )
                assertNull(
                    "no special row: $format $raw",
                    Gs1Prefix.specialKind(format, raw)
                )
                assertNull(
                    "no check row: $format $raw",
                    Gs1CheckDigit.cardValue(format, raw)
                )
            }
        }
        // Positive control: the same digits under EAN-13 DO get
        // the rows — the gate is the format, not the content.
        assertTrue(
            Gs1Prefix.registrationPlace("EAN_13", "6901234567892") != null
        )
        assertTrue(
            Gs1CheckDigit.cardValue("EAN_13", "6901234567892") != null
        )
    }

    // ---- Payment / login never get GS1 rows ---------------------

    @Test
    fun paymentAndLoginNeverGetGs1Rows() {
        val raws = listOf(
            "https://qr.alipay.com/fkx12345abcdef",
            "wxp://f2f0AbCd1234EfGh",
            "https://login.weixin.qq.com/l/AbCdEf",
            "https://txz.qq.com/p?k=AbCd&f=7150",
            "tg://login?token=AbCdEf"
        )
        for (raw in raws) {
            assertNull(Gs1Prefix.registrationPlace("QR_CODE", raw))
            assertNull(Gs1Prefix.specialKind("QR_CODE", raw))
            assertNull(Gs1CheckDigit.cardValue("QR_CODE", raw))
        }
    }

    // ---- Envelope vs the new layers -----------------------------

    @Test
    fun envelopeAgainstNewLayers() {
        val raw = "TXE1:AAAAbbbbCCCC"
        assertTrue(classifyContent(raw, "QR_CODE") is ScanContent.Encrypted)
        assertTrue(!FriendCodeLogic.isFriendCode(raw))
        assertNull(MedicalCodeLogic.detect(raw, "QR_CODE"))
        assertNull(Gs1Prefix.registrationPlace("QR_CODE", raw))
        assertNull(Gs1CheckDigit.cardValue("QR_CODE", raw))
    }

    // ---- Action-set gates (logic level) -------------------------

    @Test
    fun actionSetGatesMatchThePageRules() {
        // "生成同款碼": recognition-only formats are blocked
        // honestly — DataBar, Micro QR, rMQR, MaxiCode and the
        // noise code have no create side by the user's ruling.
        for (format in listOf(
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED",
            "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE", "NOISE"
        )) {
            assertTrue(
                "$format must be blocked from recreate",
                RecreateCodeLogic.plan(format, "0102001234567893")
                    is RecreateCodeLogic.Plan.Blocked
            )
        }
        // Ordinary formats still render.
        assertTrue(
            RecreateCodeLogic.plan("QR_CODE", "hello")
                is RecreateCodeLogic.Plan.Render
        )
        assertTrue(
            RecreateCodeLogic.plan("EAN_13", "6901234567892")
                is RecreateCodeLogic.Plan.Render
        )
        // "改一改再做一個": only plain text and URLs.
        assertTrue(
            EditAsTextLogic.editableText(
                ScanContent.PlainText("hello", "QR_CODE")
            ) == "hello"
        )
        assertTrue(
            EditAsTextLogic.editableText(
                ScanContent.Url("https://example.com", "https://example.com")
            ) != null
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.Wifi("WIFI:T:WPA;S:x;;", "x", "pw", "WPA", false)
            )
        )
        assertNull(
            EditAsTextLogic.editableText(ScanContent.Encrypted("TXE1:AAAA"))
        )
        assertNull(
            EditAsTextLogic.editableText(
                ScanContent.LoginAuth("https://login.weixin.qq.com/l/AbCd", "微信")
            )
        )
        // "存為聯繫人" tile: only a bare phone number or a
        // bare email address; a business card already has it
        // as its primary action.
        assertTrue(
            ContactSaveLogic.prefillFor(
                ScanContent.Phone("tel:13800000000", "13800000000")
            ) != null
        )
        assertTrue(
            ContactSaveLogic.prefillFor(
                ScanContent.Email("a@b.com", "a@b.com", null, null)
            ) != null
        )
        assertNull(
            ContactSaveLogic.prefillFor(
                ScanContent.PlainText("hello", "QR_CODE")
            )
        )
        assertNull(
            ContactSaveLogic.prefillFor(
                ScanContent.Url("https://example.com", "https://example.com")
            )
        )
    }
}
