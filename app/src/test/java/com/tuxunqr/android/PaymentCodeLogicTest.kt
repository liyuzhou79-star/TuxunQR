package com.tuxunqr.android

import com.tuxunqr.android.qr.PaymentCodeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Payment-code recognition (v1.0.104). The positive samples follow
 * the published formats (WeChat Pay's own QR spec examples, the
 * qr.alipay.com host, EMVCo merchant-presented payloads); the EMV
 * payloads are assembled here with a real CRC, and the CRC routine
 * itself is pinned by the canonical CCITT-FALSE check value so the
 * builder and the verifier cannot share a misunderstanding.
 */
class PaymentCodeLogicTest {

    @Test
    fun crcMatchesTheCanonicalCheckValue() {
        // CRC-16/CCITT-FALSE of ASCII "123456789" is 0x29B1.
        assertEquals(0x29B1, PaymentCodeLogic.crc16Ccitt("123456789"))
    }

    @Test
    fun wechatPatterns() {
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("wxp://f2f0abc123def456")
        )
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect("weixin://wxpay/bizpayurl?pr=AbCdEf123")
        )
        assertEquals(
            PaymentCodeLogic.Kind.WECHAT,
            PaymentCodeLogic.detect(
                "https://payapp.weixin.qq.com/materialqr/entry/home?id=xyz"
            )
        )
    }

    @Test
    fun alipayHostOnly() {
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("https://qr.alipay.com/fkx1234567890abcdef")
        )
        assertEquals(
            PaymentCodeLogic.Kind.ALIPAY,
            PaymentCodeLogic.detect("HTTPS://QR.ALIPAY.COM/bax999888")
        )
        // Other alipay hosts are not collection codes on evidence.
        assertNull(PaymentCodeLogic.detect("https://www.alipay.com/"))
        // Host lookalikes must not pass the equality check.
        assertNull(PaymentCodeLogic.detect("https://qr.alipay.com.evil.example/x"))
        assertNull(PaymentCodeLogic.detect("https://evil.example/?u=qr.alipay.com"))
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

    private fun unionPayByTemplate15(): String = emv(
        "00" to "01",
        "01" to "12",
        "15" to "1234567890123456",
        "53" to "156",
        "58" to "CN",
        "59" to "TESTSHOP",
        "60" to "SHENZHEN"
    )

    @Test
    fun unionPayByMerchantTemplate15() {
        val payload = unionPayByTemplate15()
        assertTrue(PaymentCodeLogic.isUnionPayEmv(payload))
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(payload)
        )
    }

    @Test
    fun unionPayByAidTemplate() {
        val template = "0010A000000333" + "0108" + "87654321"
        val payload = emv(
            "00" to "01",
            "01" to "12",
            "29" to template,
            "53" to "156",
            "58" to "CN",
            "59" to "TESTSHOP"
        )
        assertEquals(
            PaymentCodeLogic.Kind.UNIONPAY,
            PaymentCodeLogic.detect(payload)
        )
        // Same AID template but another country: not claimed.
        val foreign = emv(
            "00" to "01",
            "01" to "12",
            "29" to template,
            "53" to "704",
            "58" to "VN",
            "59" to "TESTSHOP"
        )
        assertNull(PaymentCodeLogic.detect(foreign))
    }

    @Test
    fun otherEmvSchemesAreNotClaimed() {
        // Visa's merchant account range is 02..03.
        val visa = emv(
            "00" to "01",
            "01" to "12",
            "02" to "4111111111111111",
            "53" to "840",
            "58" to "US",
            "59" to "SHOP"
        )
        assertNull(PaymentCodeLogic.detect(visa))
    }

    @Test
    fun malformedEmvIsRejected() {
        val good = unionPayByTemplate15()
        // Corrupt the CRC.
        val badCrc = good.dropLast(1) + if (good.last() == '0') '1' else '0'
        assertNull(PaymentCodeLogic.detect(badCrc))
        // Truncation breaks the TLV walk.
        assertNull(PaymentCodeLogic.detect(good.dropLast(6)))
        // Right prefix, nonsense body.
        assertNull(PaymentCodeLogic.detect("000201999999999999"))
        // A plain number string that merely starts alike.
        assertNull(PaymentCodeLogic.detect("0002010102123456"))
    }

    @Test
    fun ordinaryContentIsNotPayment() {
        assertNull(PaymentCodeLogic.detect("https://example.com/pay"))
        assertNull(PaymentCodeLogic.detect("hello world"))
        assertNull(PaymentCodeLogic.detect("WIFI:T:WPA;S:x;P:y;;"))
        assertNull(PaymentCodeLogic.detect(""))
        assertNull(PaymentCodeLogic.historySuffix("https://example.com"))
        assertEquals(
            "支付寶收款碼",
            PaymentCodeLogic.historySuffix("https://qr.alipay.com/fkx000")
        )
    }
}
