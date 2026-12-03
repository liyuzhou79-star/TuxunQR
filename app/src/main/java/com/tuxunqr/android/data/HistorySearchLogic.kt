package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic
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
 *
 * Cost shape (v1.0.188, measured on the 500-entry probe):
 * a total-miss query used to pay every detector for every entry
 * (~8.7 ms per filter on the local JVM). The per-query work is
 * now prepared once in [PreparedQuery] and the expensive
 * detectors run only when the query could possibly hit their
 * label — a label hit is a substring relation, so a query that
 * is a substring of none of a group's labels can never hit
 * that group and the whole group is skipped, entry for entry.
 * The substring faces (content, note, format name) always run;
 * the gates only ever skip work that provably cannot hit, so
 * results are identical — Batch62PerfTest pins old-vs-new
 * equality over a mixed corpus and a query set covering every
 * label face and every miss.
 */
object HistorySearchLogic {

    /**
     * Full-width ASCII (U+FF01–FF5E) folds to its half-width
     * twin and the ideographic space (U+3000) to a plain space;
     * every other character passes through. Applied to both the
     * query and the searched text, so ６９２３ finds 6923 and
     * ｗｉｆｉ finds WIFI. When nothing needs folding the input
     * is returned as-is (v1.0.188): the common case — plain
     * ASCII or CJK text — then costs one scan and zero
     * allocation instead of a StringBuilder plus a new string
     * per entry per keystroke.
     */
    fun normalize(text: String): String {
        for (c in text) {
            if (c == '　' || c in '！'..'～') {
                val sb = StringBuilder(text.length)
                for (d in text) {
                    sb.append(
                        when {
                            d == '　' -> ' '
                            d in '！'..'～' -> (d.code - 0xFEE0).toChar()
                            else -> d
                        }
                    )
                }
                return sb.toString()
            }
        }
        return text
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
     * Every content-type label [typeLabels] can ever return
     * (v1.0.188): the union over all [ScanContent] variants plus
     * the 條碼 face for one-dimensional formats. The type gate
     * checks the query against this list; Batch62PerfTest pins
     * the union against the labels each variant actually
     * produces, so a new label added to [typeLabels] without
     * joining this list fails the test instead of silently
     * disappearing from search.
     */
    val ALL_TYPE_LABELS: List<String> = listOf(
        "網址", "連結", "WiFi", "無線網絡", "名片", "聯繫人",
        "電話", "郵件", "電郵", "短信", "短訊", "位置", "地點",
        "日曆", "事件", "加密", "加密信封", "文字", "條碼"
    )

    /** The same labels in the display language (search faces). */
    fun allTypeLabels(
        language: String = LanguageLogic.TRADITIONAL
    ): List<String> = ALL_TYPE_LABELS.map { tr(it, language) }

    /**
     * A query prepared once per filter call (v1.0.188). The
     * normalised and compact forms used to be recomputed for
     * every entry; the four gates are substring checks against
     * the fixed label sets, so each detector runs only when its
     * label could match. An empty compact query opens every
     * gate (labelHit is false for it anyway, so nothing is
     * lost — the detectors simply run as before).
     */
    class PreparedQuery(
        query: String,
        val language: String = LanguageLogic.TRADITIONAL
    ) {
        /** Normalised, trimmed query — the substring faces' input. */
        val normalized: String = normalize(query).trim()

        /** Compact query — the label faces' input. */
        val compact: String = compact(normalized)

        /** True when some payment kind's label could contain the query. */
        val mayHitPayment: Boolean =
            compact.isEmpty() || PaymentCodeLogic.Kind.values().any {
                compact(PaymentCodeLogic.kindLabel(it, language)).contains(compact)
            }

        /** True when some medical kind's label could contain the query. */
        val mayHitMedical: Boolean =
            compact.isEmpty() || MedicalCodeLogic.Kind.values().any {
                compact(MedicalCodeLogic.kindLabel(it, language)).contains(compact)
            }

        /**
         * True when some login platform name or the login type
         * label could contain the query — the same contains
         * rule [LoginAuthLogic.matchesQuery] applies, on the
         * same normalised query.
         */
        val mayHitLogin: Boolean =
            LoginAuthLogic.platformNames(language).any {
                it.contains(normalized, ignoreCase = true)
            } || tr(LoginAuthLogic.TYPE_LABEL, language)
                .contains(normalized, ignoreCase = true)

        /** True when some content-type label could contain the query. */
        val mayHitType: Boolean =
            compact.isEmpty() || allTypeLabels(language).any {
                compact(it).contains(compact)
            }
    }

    /** Prepare [query] once; pass the result to [matches]. */
    fun prepare(
        query: String,
        language: String = LanguageLogic.TRADITIONAL
    ): PreparedQuery = PreparedQuery(query, language)

    /**
     * Search labels for the entry's content type, from the same
     * classification the result page shows. Login entries return
     * nothing here: their platform face is [LoginAuthLogic]'s.
     */
    fun typeLabels(
        entry: HistoryEntry,
        language: String = LanguageLogic.TRADITIONAL
    ): List<String> {
        val labels = ArrayList<String>()
        if (entry.format in ONE_DIMENSIONAL) labels += tr("條碼", language)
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
        }.map { tr(it, language) }
        return labels
    }

    /** True when [query] finds [entry] under the rules above. */
    fun matches(
        entry: HistoryEntry,
        query: String,
        language: String = LanguageLogic.TRADITIONAL
    ): Boolean =
        matches(entry, prepare(query, language))

    /** True when the prepared [query] finds [entry]. */
    fun matches(entry: HistoryEntry, query: PreparedQuery): Boolean {
        val q = query.normalized
        if (q.isEmpty()) return false
        if (normalize(entry.content).contains(q, ignoreCase = true)) return true
        if (entry.note.isNotEmpty() &&
            normalize(entry.note).contains(q, ignoreCase = true)
        ) return true
        val cq = query.compact
        if (labelHit(FormatNames.displayName(entry.format, query.language), cq)) return true
        if (query.mayHitPayment) {
            PaymentCodeLogic.detect(entry.content)?.let { kind ->
                if (labelHit(PaymentCodeLogic.kindLabel(kind, query.language), cq)) return true
            }
        }
        if (query.mayHitMedical) {
            MedicalCodeLogic.detectKind(entry.content, entry.format)?.let { kind ->
                if (labelHit(MedicalCodeLogic.kindLabel(kind, query.language), cq)) return true
            }
        }
        if (query.mayHitLogin && LoginAuthLogic.matchesQuery(entry.content, q, query.language)) return true
        if (query.mayHitType) {
            return typeLabels(entry, query.language).any { labelHit(it, cq) }
        }
        return false
    }
}
