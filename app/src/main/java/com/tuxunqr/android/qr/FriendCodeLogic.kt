package com.tuxunqr.android.qr

/**
 * TuxunChat add-friend codes (v1.0.171): scanning one jumps
 * straight into TuxunChat — no result page, no intermediate
 * screen (the user's ruling, 2026-12-02). The gate mirrors
 * TuxunChat's own parser word for word, re-read from its repo
 * (util/QrContent.kt `parseIdentifier`, util/Validation.kt
 * `isUsernameValid`, util/TChatIdRules.kt `isValid`) on
 * 2026-12-02, so a code TuxunChat itself would reject never
 * triggers a jump here either:
 *
 * - the content, trimmed, starts with `tuxunchat://user/`;
 * - the rest, trimmed, is non-empty and contains no '/' and
 *   no space;
 * - and it is a valid identifier under EITHER rule set: a
 *   username (`^[A-Za-z0-9_]{3,20}$`) or a TChatID
 *   (`^[A-Za-z0-9]{1,16}$`). New codes carry the TChatID when
 *   the account has one, the username otherwise, so both
 *   generations must pass.
 *
 * Anything else — an https lookalike, an upper-case scheme,
 * an extra path segment, an identifier with '-' or an
 * underscore TChatID of under three characters — is not a
 * friend code and lands on the ordinary result page.
 */
object FriendCodeLogic {

    const val PREFIX = "tuxunchat://user/"

    private val USERNAME_RE = Regex("^[A-Za-z0-9_]{3,20}$")
    private val TCHAT_ID_RE = Regex("^[A-Za-z0-9]{1,16}$")

    /** The identifier when [content] is a friend code, else null. */
    fun parseIdentifier(content: String): String? {
        val text = content.trim()
        if (!text.startsWith(PREFIX)) return null
        val identifier = text.removePrefix(PREFIX).trim()
        if (identifier.isEmpty() || identifier.contains('/') ||
            identifier.contains(' ')
        ) {
            return null
        }
        return if (USERNAME_RE.matches(identifier) ||
            TCHAT_ID_RE.matches(identifier)
        ) {
            identifier
        } else {
            null
        }
    }

    fun isFriendCode(content: String): Boolean =
        parseIdentifier(content) != null

    /** The URI to hand to ACTION_VIEW for a friend code. */
    fun jumpUri(content: String): String = content.trim()
}
