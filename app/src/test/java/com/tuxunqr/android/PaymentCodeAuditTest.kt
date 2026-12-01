package com.tuxunqr.android

import com.tuxunqr.android.qr.PaymentCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Batch-35 closing audit (v1.0.106): the lookalike sweep.
 * Payment labels move the user toward a payment page, so the
 * detector must fail closed — every string here that is not a
 * real, evidence-shaped payment code must come back null, and
 * the conservative misses (port / trailing-dot hosts) are pinned
 * as deliberate: a missed label costs one tap, a wrong label
 * costs trust.
 */
class PaymentCodeAuditTest {

    @Test
    fun userinfoSpoofsDoNotPass() {
        // The host is evil.example; qr.alipay.com is only userinfo.
        assertNull(
            PaymentCodeLogic.detect("https://qr.alipay.com@evil.example/fkx123")
        )
        assertNull(
            PaymentCodeLogic.detect("https://payapp.weixin.qq.com@evil.example/x")
        )
        // Userinfo in front of the real host is ordinary URL
        // semantics: the host really is qr.alipay.com.
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://user@qr.alipay.com/fkx123")
        )
    }

    @Test
    fun hostShapeEdgesAreConservativeMisses() {
        // Issued codes never carry a port or a trailing dot; both
        // shapes miss on purpose rather than fuzzy-matching.
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com:443/fkx123"))
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com./fkx123"))
        // No scheme, no label: real collection codes are full URLs.
        assertNull(PaymentCodeLogic.detect("qr.alipay.com/fkx123"))
    }

    @Test
    fun schemeCaseAndPadding() {
        // Decoded content is trimmed before matching.
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("  wxp://f2f0abc123  ")
        )
        // Issued wxp codes are lowercase; an uppercase lookalike is
        // not an issued code and is not claimed.
        assertNull(PaymentCodeLogic.detect("WXP://F2F0ABC123"))
        // The marker must be at the very start, not buried in text.
        assertNull(PaymentCodeLogic.detect("see wxp://f2f0abc123 here"))
        assertNull(PaymentCodeLogic.detect("xweixin://wxpay/bizpayurl?pr=a"))
    }

    /** Assemble an EMV payload from fields and append a valid CRC. */
    private fun emv(vararg fields: Pair<String, String>): String {
        val body = StringBuilder()
        for ((id, value) in fields) {
            body.append(id)
            body.append(value.length.toString().padStart(2, '0'))
            body.append(value)
        }
        body.append("6304")
        val crc = PaymentCodeLogic.crc16Ccitt(body.toString())
        body.append(crc.toString(16).uppercase().padStart(4, '0'))
        return body.toString()
    }

    @Test
    fun emvStrictnessEdges() {
        // Template 16 is UnionPay's range too.
        val bySixteen = emv(
            "00" to "01", "01" to "12",
            "16" to "9876543210987654",
            "53" to "156", "58" to "CN", "59" to "SHOP"
        )
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(bySixteen)
        )
        // A field after the CRC breaks the EMV shape: the CRC
        // field must be the last one.
        val trailing = emv(
            "00" to "01", "01" to "12",
            "15" to "1234567890123456",
            "53" to "156", "58" to "CN", "59" to "SHOP"
        ) + "52040000"
        assertNull(PaymentCodeLogic.detect(trailing))
        // The UnionPay AID inside a template below id 26 is not a
        // merchant account template position — not claimed.
        val lowTemplate = emv(
            "00" to "01", "01" to "12",
            "25" to ("0010A000000333" + "0108" + "87654321"),
            "53" to "156", "58" to "CN", "59" to "SHOP"
        )
        assertNull(PaymentCodeLogic.detect(lowTemplate))
        // A newline anywhere breaks the TLV walk.
        val withNewline = bySixteen.substring(0, 10) + "\n" +
            bySixteen.substring(10)
        assertNull(PaymentCodeLogic.detect(withNewline))
    }

    @Test
    fun structuredContentIsNeverPayment() {
        assertNull(PaymentCodeLogic.detect("BEGIN:VCARD\nVERSION:3.0\nFN:X\nEND:VCARD"))
        assertNull(PaymentCodeLogic.detect("tel:+8613800000000"))
        assertNull(PaymentCodeLogic.detect("mailto:a@example.com"))
        assertNull(PaymentCodeLogic.detect("geo:22.5,114.1"))
        assertNull(PaymentCodeLogic.detect("000201"))
        assertNull(PaymentCodeLogic.detect("   "))
    }
}
