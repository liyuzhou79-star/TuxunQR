package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic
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
 * - miHoYo (v1.0.124): host user.mihoyo.com with path
 *   /qr_code_in_game.html and a ticket= parameter (the in-game
 *   scan-login link; two real decoded samples sit in the
 *   MHY_Scanner project's tests, and SIMNet's v1 handler parses
 *   exactly this shape), or a /login-platform/ path prefix with
 *   a tk= parameter (SIMNet's v2 handler reads tk/token_types
 *   and posts them to scanQRLogin / confirmQRLogin).
 * - WhatsApp (v1.0.124): host wa.me with path
 *   /settings/linked_devices and a fragment of at least four
 *   comma-separated parts — the current linked-device pairing
 *   payload, per whatsmeow's makeQRData (ref, noise key,
 *   identity key, adv secret, client type). The older bare
 *   comma string without the wa.me prefix is not a link and is
 *   deliberately not matched.
 * - Steam (v1.0.138): host s.team with path /q/<digits>/<digits>
 *   (second segment at least 8 digits) — the QR-login challenge
 *   URL. A real decoded sample (s.team/q/1/1711614348354244891)
 *   was published in the Evil QR phishing research (unsafe.sh),
 *   and both node-steam-session and steamguard-cli confirm the
 *   code content is exactly the server-issued challenge_url
 *   string from BeginAuthSessionViaQR.
 * - NetEase Cloud Music (v1.0.138): host music.163.com with
 *   path /login and a codekey= parameter — the web scan-login
 *   link. Multiple independent open-source clients (the Kodi
 *   music163 plugin, the NeteaseCloudMusicApi ecosystem) build
 *   the QR from exactly this URL around the server-issued
 *   unikey, matching the official /login/qr/create qrurl.
 *
 * Platforms whose login-code payloads could not be verified are
 * NOT in the table. Round two (v1.0.124) re-checked the rest:
 * Taobao (generate/check endpoints on qrlogin.taobao.com are
 * documented in DecryptLogin, but no verifiable decoded sample
 * of the code content itself), Alipay (only the openauth OAuth
 * endpoints are public; its own scan-login payload is not),
 * Douyin and NetEase (no confirmed payload shape), Weibo (the
 * login.sina.com.cn/sso/qrcode image/check endpoints are
 * documented, but the code content itself is not), Steam (a
 * challenge_url exists per steamguard-cli / JavaSteam docs,
 * but its host/path shape could not be verified from a decoded
 * sample). Round three (v1.0.138) closed the Steam and NetEase
 * gaps with the evidence above and re-checked the remaining
 * four: Taobao (still only flow descriptions — one write-up
 * decoded a login code and described it only as "a short URL
 * with a login_token", never printing the content), Alipay
 * login (still only open-platform OAuth and payment material,
 * no scan-login payload), Douyin (only signing-algorithm repos
 * and open-platform OAuth; no first-party web scan-login
 * payload shape), Weibo (no payload shape in any source found).
 * Misses are fine — an unrecognised link simply lands on the
 * normal result page — false hits are not: every row pins
 * host + path (+ parameter), never a bare domain, so ordinary
 * links from the same platforms (qq.com pages, weixin articles,
 * discord invites, t.me links, wa.me chat links, mihoyo.com
 * pages, steamcommunity.com pages, music.163.com song links)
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
            host == "user.mihoyo.com" && path == "/qr_code_in_game.html" &&
                hasQueryParam(uri, "ticket") -> "米哈遊"
            host == "user.mihoyo.com" && path.startsWith("/login-platform/") &&
                hasQueryParam(uri, "tk") -> "米哈遊"
            host == "wa.me" && path == "/settings/linked_devices" &&
                hasPairingFragment(uri) -> "WhatsApp"
            host == "s.team" && isSteamChallengePath(path) -> "Steam"
            host == "music.163.com" && path == "/login" &&
                hasQueryParam(uri, "codekey") -> "網易雲音樂"
            else -> null
        }
    }

    /**
     * The Steam challenge URL is /q/<version>/<challenge id>,
     * both segments numeric (the verified sample is
     * /q/1/1711614348354244891). Requiring the full numeric
     * shape keeps any other s.team short link — and any
     * hand-made lookalike — out of the table.
     */
    private fun isSteamChallengePath(path: String): Boolean {
        val segments = path.split('/').filter { it.isNotEmpty() }
        if (segments.size != 3 || segments[0] != "q") return false
        val version = segments[1]
        val challengeId = segments[2]
        return version.isNotEmpty() && version.all { it.isDigit() } &&
            challengeId.length >= 8 && challengeId.all { it.isDigit() }
    }

    /**
     * The WhatsApp pairing payload rides in the fragment as
     * comma-separated key material (ref, noise key, identity
     * key, adv secret, client type in the current format). A
     * bare /settings/linked_devices link without that fragment
     * is just a settings deep link, not a login code.
     */
    private fun hasPairingFragment(uri: URI): Boolean {
        val fragment = uri.rawFragment ?: return false
        return fragment.split(',').size >= 4
    }

    /** The type label history rows and search share (v1.0.128). */
    const val TYPE_LABEL = "登錄授權碼"

    /**
     * Every platform name [detect] can return (v1.0.188): the
     * search gate in HistorySearchLogic checks a query against
     * this list before paying for a per-entry detect — a query
     * that is a substring of no name here (and not of
     * [TYPE_LABEL]) can never hit the login face, so detect is
     * skipped outright. Add a name here whenever a platform is
     * added to [detect]; Batch62PerfTest pins the list against
     * the nine known platforms.
     */
    val PLATFORM_NAMES: List<String> = listOf(
        "微信", "QQ", "Discord", "Telegram", "嗶哩嗶哩",
        "米哈遊", "WhatsApp", "Steam", "網易雲音樂"
    )

    /**
     * History-row suffix for a login-authorisation entry
     * (v1.0.128), the same shape PaymentCodeLogic.historySuffix
     * gives collection codes: "登錄授權碼 · {平台}", or null for
     * anything else. The two suffixes can never both fire on one
     * row — the classifiers are structurally exclusive (pinned
     * in the v1.0.126 chain audit).
     */
    fun historySuffix(
        raw: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? =
        detect(raw)?.let { tr(TYPE_LABEL, language) + " · " + tr(it, language) }

    /** Platform names in the display language (search gate). */
    fun platformNames(
        language: String = LanguageLogic.TRADITIONAL
    ): List<String> = PLATFORM_NAMES.map { tr(it, language) }

    /**
     * History search by platform or type name (v1.0.128): the
     * stored content is the raw link (login.weixin.qq.com…), so
     * without this a search for 「微信」 or 「登錄授權」 found
     * nothing. True when [raw] is a login payload and [query]
     * names its platform or the type itself; blank queries and
     * non-login content never match here (the caller's own
     * content/note matching covers those).
     */
    fun matchesQuery(
        raw: String,
        query: String,
        language: String = LanguageLogic.TRADITIONAL
    ): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return false
        val platform = detect(raw) ?: return false
        return tr(platform, language).contains(q, ignoreCase = true) ||
            tr(TYPE_LABEL, language).contains(q, ignoreCase = true)
    }

    /**
     * Package of the platform's own app, for the explain page's
     * "open the app" button (v1.0.125). The button only ever
     * launches the app itself — no payload is handed over, and
     * launching is not authorising: the confirm step still
     * happens inside that app, with its own scanner. Null for a
     * platform with no mapped package.
     */
    fun appPackageName(platform: String): String? = when (platform) {
        "微信" -> "com.tencent.mm"
        "QQ" -> "com.tencent.mobileqq"
        "Discord" -> "com.discord"
        "Telegram" -> "org.telegram.messenger"
        "嗶哩嗶哩" -> "tv.danmaku.bili"
        "米哈遊" -> "com.mihoyo.hyperion"
        "WhatsApp" -> "com.whatsapp"
        "Steam" -> "com.valvesoftware.android.steam.community"
        "網易雲音樂" -> "com.netease.cloudmusic"
        else -> null
    }

    private fun hasQueryParam(uri: URI, name: String): Boolean {
        val query = uri.rawQuery ?: return false
        return query.split('&').any { pair ->
            pair.substringBefore('=') == name && pair.contains('=')
        }
    }
}
