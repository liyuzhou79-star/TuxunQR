package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * Splits a classified URL into the two parts the result page
 * shows — scheme and host — and decides the "unencrypted
 * connection" warnings. Pure JVM; the single implementation
 * behind the result-page breakdown card, the http open
 * confirmation and the history-row warning, so all three
 * surfaces always agree.
 *
 * Honest scope: this only ever runs on [ScanContent.Url]
 * payloads, whose `url` the classifier (ZXing) has already
 * normalised to carry a scheme. Bare text that merely looks
 * like a domain is classified elsewhere and is never forced
 * through here.
 */
object UrlParts {

    data class Parts(val scheme: String, val host: String)

    private val SCHEME = Regex("[a-zA-Z][a-zA-Z0-9+.-]*")

    /**
     * Parses `scheme://authority/...`. The host is returned
     * exactly as written (port and IPv6 brackets kept, no
     * punycode or case folding) with any userinfo stripped.
     * Returns null for anything that is not in that shape —
     * callers then fall back to showing the raw text only.
     */
    fun parse(url: String): Parts? {
        val schemeEnd = url.indexOf("://")
        if (schemeEnd <= 0) return null
        val schemeRaw = url.substring(0, schemeEnd)
        if (!SCHEME.matches(schemeRaw)) return null
        val rest = url.substring(schemeEnd + 3)
        val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
        if (authority.isEmpty()) return null
        val host = authority.substringAfterLast('@')
        if (host.isEmpty()) return null
        return Parts(scheme = schemeRaw.lowercase(), host = host)
    }

    /** True only for a parseable http URL (https never warns). */
    fun isUnencryptedHttp(url: String): Boolean = parse(url)?.scheme == "http"

    /**
     * The result-page breakdown lines: 協議 / 域名, plus a
     * 提醒 line for unencrypted http. Null when [url] does not
     * parse — the page then shows the raw text card alone.
     */
    fun cardLines(
        url: String,
        language: String = LanguageLogic.TRADITIONAL
    ): List<Pair<String, String>>? {
        val parts = parse(url) ?: return null
        return buildList {
            add(tr("協議", language) to parts.scheme)
            add(tr("域名", language) to parts.host)
            if (parts.scheme == "http") {
                add(
                    tr("提醒", language) to
                        tr("未加密連接（http），內容在傳輸途中可能被別人看到", language)
                )
            }
        }
    }

    /**
     * The history-row warning, same "only a warning earns row
     * space" rule as the GS1 check-digit line: non-null only
     * when the entry classifies as a URL and that URL is
     * unencrypted http.
     */
    fun historyWarning(
        format: String?,
        content: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? {
        val classified = classifyContent(content, format)
        if (classified !is ScanContent.Url) return null
        return if (isUnencryptedHttp(classified.url)) {
            tr("未加密連接", language)
        } else {
            null
        }
    }
}
