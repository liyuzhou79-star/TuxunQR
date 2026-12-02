package com.tuxunqr.android.data

import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.LoginAuthLogic
import com.tuxunqr.android.qr.MedicalCodeLogic
import com.tuxunqr.android.qr.PaymentCodeLogic
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent

/**
 * History free-text search (v1.0.158). Before this version the
 * filter matched only the raw content, the note, and — for login
 * entries — the platform name; a measured 500-entry drill found
 * the searches a user actually tries failing: full-width digits
 * or letters typed on a CJK keyboard, payment brand names
 * （支付寶/微信/雲閃付）, content-type names （名片/電話/日曆…),
 * and format names (EAN, Data Matrix).
 *
 * The match runs in cheap-to-expensive order and short-circuits:
 *  1. width-normalised substring over content and note (the old
 *     rule, widened by normalisation — a half-width query keeps
 *     exactly its old hit set);
 *  2. label faces, compared compactly (spaces / hyphens /
 *     underscores stripped, lowercased, width-normalised):
 *     the format display name, the payment brand label, the
 *     login platform (via [LoginAuthLogic.matchesQuery], the
 *     v1.0.128 rule, unchanged), and content-type labels from
 *     [classifyContent] — the most expensive face, so it runs
 *     only when everything cheaper missed;
 *  3. one-dimensional formats also carry the 條碼 label.
 */
object HistorySearchLogic {

    /**
     * Full-width ASCII (U+FF01–FF5E) folds to its half-width
     * twin and the ideographic space (U+3000) to a plain space;
     * every other character passes through. Applied to both the
     * query and the searched text, so ６９２３ finds 6923 and
     * ｗｉｆｉ finds WIFI.
     */
    fun normalize(text: String): String {
        val sb = StringBuilder(text.length)
        for (c in text) {
            sb.append(
                when {
                    c == '　' -> ' '
                    c in '！'..'～' -> (c.code - 0xFEE0).toChar()
                    else -> c
                }
            )
        }
        return sb.toString()
    }

    /** Compact form for label matching: normalised, lowercased,
     *  with spaces, hyphens and underscores removed — so
     *  "code128", "CODE-128" and "Code 128" are the same query. */
    private fun compact(text: String): String =
        normalize(text).lowercase().filter { it != ' ' && it != '-' && it != '_' }

    private fun labelHit(label: String, compactQuery: String): Boolean =
        compactQuery.isNotEmpty() && compact(label).contains(compactQuery)

    /** One-dimensional formats of the fixed 13-format set. */
    private val ONE_DIMENSIONAL = setOf(
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR"
    )

    /**
     * Search labels for the entry's content type, from the same
     * classification the result page shows. Login entries return
     * nothing here: their platform face is [LoginAuthLogic]'s.
     */
    fun typeLabels(entry: HistoryEntry): List<String> {
        val labels = ArrayList<String>()
        if (entry.format in ONE_DIMENSIONAL) labels += "條碼"
        labels += when (classifyContent(entry.content, entry.format)) {
            is ScanContent.Url -> listOf("網址", "連結")
            is ScanContent.Wifi -> listOf("WiFi", "無線網絡")
            is ScanContent.Contact -> listOf("名片", "聯繫人")
            is ScanContent.Phone -> listOf("電話")
            is ScanContent.Email -> listOf("郵件", "電郵")
            is ScanContent.Sms -> listOf("短信", "短訊")
            is ScanContent.Geo -> listOf("位置", "地點")
            is ScanContent.CalendarEvent -> listOf("日曆", "事件")
            is ScanContent.Encrypted -> listOf("加密", "加密信封")
            is ScanContent.LoginAuth -> emptyList()
            is ScanContent.PlainText -> listOf("文字")
        }
        return labels
    }

    /** True when [query] finds [entry] under the rules above. */
    fun matches(entry: HistoryEntry, query: String): Boolean {
        val q = normalize(query).trim()
        if (q.isEmpty()) return false
        if (normalize(entry.content).contains(q, ignoreCase = true)) return true
        if (entry.note.isNotEmpty() &&
            normalize(entry.note).contains(q, ignoreCase = true)
        ) return true
        val cq = compact(q)
        if (labelHit(FormatNames.displayName(entry.format), cq)) return true
        PaymentCodeLogic.detect(entry.content)?.let { kind ->
            if (labelHit(PaymentCodeLogic.kindLabel(kind), cq)) return true
        }
        MedicalCodeLogic.detectKind(entry.content, entry.format)?.let { kind ->
            if (labelHit(MedicalCodeLogic.kindLabel(kind), cq)) return true
        }
        if (LoginAuthLogic.matchesQuery(entry.content, q)) return true
        return typeLabels(entry).any { labelHit(it, cq) }
    }
}
