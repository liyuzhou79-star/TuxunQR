package com.tuxunqr.android.qr

import java.net.URI

/**
 * Login-authorisation code detection (v1.0.121): codes whose last
 * step — tapping "confirm login" — can only happen inside the
 * platform's own app, because the identity it checks lives only
 * there. TuxunQR cannot finish such a login and never pretends
 * otherwise; a hit routes to a plain-language explain page
 * instead of the normal result page.
 *
 * The table is deliberately short and every row was verified
 * against a real login-code sample or platform documentation
 * before being added (2026-12-01):
 * - WeChat: host login.weixin.qq.com (the scan-login page, any
 *   path), or open.weixin.qq.com with path /connect/qrconnect
 *   (the website QR-login endpoint).
 * - QQ: host txz.qq.com, path /p, with a k= query parameter
 *   (the QQ scan-login short link).
 * - Discord: host discord.com, path prefix /ra/ (remote-auth
 *   fingerprint links used for QR login).
 * - Telegram: the tg://login?token= scheme form (desktop login,
 *   from Telegram's own API documentation).
 * - Bilibili: host passport.bilibili.com with /qrcode/ in the
 *   path (the passport scan-login endpoints).
 *
 * Platforms whose login-code payloads could not be verified are
 * NOT in the table (Alipay, Taobao, Douyin, Weibo, miHoYo,
 * NetEase — no confirmed payload shape; Steam and WhatsApp login
 * codes do not carry a link at all). Misses are fine — an
 * unrecognised link simply lands on the normal result page —
 * false hits are not: every row pins host + path (+ parameter),
 * never a bare domain, so ordinary links from the same platforms
 * (qq.com pages, weixin articles, discord invites, t.me links)
 * never match.
 */
object LoginAuthLogic {

    /** Platform display name when [content] is a login-authorisation payload, else null. */
    fun detect(content: String): String? {
        val text = content.trim()
        if (text.startsWith("tg://login?token=")) return "Telegram"
        val uri = try {
            URI(text)
        } catch (e: Exception) {
            return null
        }
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path ?: ""
        return when {
            host == "login.weixin.qq.com" -> "微信"
            host == "open.weixin.qq.com" && path == "/connect/qrconnect" ->
                "微信"
            host == "txz.qq.com" && path == "/p" &&
                hasQueryParam(uri, "k") -> "QQ"
            host == "discord.com" && path.startsWith("/ra/") -> "Discord"
            host == "passport.bilibili.com" && path.contains("/qrcode/") ->
                "嗶哩嗶哩"
            else -> null
        }
    }

    private fun hasQueryParam(uri: URI, name: String): Boolean {
        val query = uri.rawQuery ?: return false
        return query.split('&').any { pair ->
            pair.substringBefore('=') == name && pair.contains('=')
        }
    }
}
