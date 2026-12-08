package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * Payment collection-code recognition (v1.0.104). Pure string logic
 * over the decoded content; every pattern here has published
 * evidence behind it (see the batch-35 card in DESIGN.md):
 *
 *  - WeChat: `wxp://` face-to-face collection codes and
 *    `weixin://wxpay/` merchant scan-pay code URLs (WeChat Pay's
 *    own QR spec and merchant docs), plus material codes on
 *    payapp.weixin.qq.com.
 *  - Alipay: any URL on host qr.alipay.com — personal collection
 *    codes (fkx…) and merchant payment links live on that host.
 *  - UnionPay （云闪付）: a strict EMVCo merchant-presented payload —
 *    full TLV walk, CRC-16/CCITT-FALSE verified, no repeated
 *    top-level id — carrying a non-empty UnionPay merchant
 *    account template (ids 15/16 are EMVCo's UnionPay range), or a 26..51 template
 *    whose global identifier starts with the UnionPay AID
 *    A000000333 together with country code CN.
 *
 * Anything else is deliberately not labelled: a wrong "payment
 * code" claim would be worse than none.
 */
object PaymentCodeLogic {

    enum class Kind { WECHAT, ALIPAY, UNIONPAY }

    /** Row/banner label for a detected kind. */
    fun kindLabel(
        kind: Kind,
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr(
        when (kind) {
            Kind.WECHAT -> "微信收款碼"
            Kind.ALIPAY -> "支付寶收款碼"
            Kind.UNIONPAY -> "雲閃付收款碼"
        },
        language
    )

    /** History-row suffix in the house style; null when not payment. */
    fun historySuffix(
        raw: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? = detect(raw)?.let { kindLabel(it, language) }

    fun detect(raw: String): Kind? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        if (text.startsWith("wxp://") || text.startsWith("weixin://wxpay/")) {
            return Kind.WECHAT
        }
        val host = UrlParts.parse(text)?.host?.lowercase()
        if (host == "qr.alipay.com") return Kind.ALIPAY
        if (host == "payapp.weixin.qq.com") return Kind.WECHAT
        if (isUnionPayEmv(text)) return Kind.UNIONPAY
        return null
    }

    /** One EMV TLV field: two-digit id, two-digit length, value. */
    data class Field(val id: String, val value: String)

    /**
     * Strict EMV TLV walk over the whole string; null when any
     * field is malformed or the fields do not cover the string
     * exactly.
     */
    fun emvFields(text: String): List<Field>? {
        if (text.length < 8) return null
        val fields = ArrayList<Field>()
        var i = 0
        while (i < text.length) {
            if (i + 4 > text.length) return null
            val id = text.substring(i, i + 2)
            val lenText = text.substring(i + 2, i + 4)
            if (!id.all { it.isDigit() } || !lenText.all { it.isDigit() }) {
                return null
            }
            val len = lenText.toInt()
            val start = i + 4
            if (start + len > text.length) return null
            fields += Field(id, text.substring(start, start + len))
            i = start + len
        }
        return fields
    }

    /** CRC-16/CCITT-FALSE (poly 0x1021, init 0xFFFF), as EMVCo uses. */
    fun crc16Ccitt(data: String): Int {
        var crc = 0xFFFF
        for (ch in data) {
            crc = crc xor ((ch.code and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) {
                    (crc shl 1) xor 0x1021
                } else {
                    crc shl 1
                }
                crc = crc and 0xFFFF
            }
        }
        return crc
    }

    /**
     * True only for a well-formed, CRC-valid EMVCo payload that
     * belongs to UnionPay by the rules in the class doc.
     */
    fun isUnionPayEmv(text: String): Boolean {
        if (!text.startsWith("000201")) return false
        val fields = emvFields(text) ?: return false
        // EMVCo data objects are unique within a payload: a
        // repeated top-level id is malformed, not a second value
        // to keep (v1.0.304). Without this, a crafted payload
        // with a duplicated UnionPay template — or a duplicated
        // country code whose last copy reads CN — and a valid
        // CRC would be mislabelled UnionPay.
        if (fields.map { it.id }.toSet().size != fields.size) return false
        val first = fields.firstOrNull() ?: return false
        if (first.id != "00" || first.value != "01") return false
        val crcField = fields.last()
        if (crcField.id != "63" || crcField.value.length != 4) return false
        // The CRC covers everything up to and including the "6304"
        // header — i.e. the whole string minus its four CRC chars.
        val expected = crcField.value.toIntOrNull(16) ?: return false
        if (crc16Ccitt(text.dropLast(4)) != expected) return false
        val byId = HashMap<String, String>()
        for (f in fields) byId[f.id] = f.value
        // An empty merchant-account template carries no account:
        // ids 15/16 with a zero-length value (length 00) and a
        // valid CRC used to count as UnionPay (v1.0.307). Only a
        // non-empty template claims membership — the 26..51 path
        // below already rejects an empty template the same way.
        if (!byId["15"].isNullOrEmpty() || !byId["16"].isNullOrEmpty()) return true
        if (byId["58"] != "CN") return false
        return fields.any { f ->
            val n = f.id.toIntOrNull() ?: -1
            n in 26..51 &&
                templateGuid(f.value)?.startsWith("A000000333") == true
        }
    }

    /** Sub-tag 00 (global identifier) of a 26..51 template value. */
    private fun templateGuid(templateValue: String): String? {
        val subs = emvFields(templateValue) ?: return null
        return subs.firstOrNull { it.id == "00" }?.value
    }
}
