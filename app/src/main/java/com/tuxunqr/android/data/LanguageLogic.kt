package com.tuxunqr.android.data

import java.util.Locale

/**
 * The app language (v1.0.203): which of the three languages the
 * app renders in — Simplified Chinese, Traditional Chinese or
 * English. Pure values; the store keeps the raw string and every
 * reader normalises through here, so a stored value from anywhere
 * (settings, a restored backup, a future version) can only ever
 * mean one of the four stored values. Modelled on
 * [AppearanceLogic]: SYSTEM is the default and reproduces the
 * pre-v1.0.203 behaviour exactly (Traditional Chinese, the only
 * language the app had).
 */
object LanguageLogic {

    const val SYSTEM = "SYSTEM"
    const val SIMPLIFIED = "SIMPLIFIED"
    const val TRADITIONAL = "TRADITIONAL"
    const val ENGLISH = "ENGLISH"

    /** All stored values, in the order the settings page lists them. */
    val MODES = listOf(SYSTEM, SIMPLIFIED, TRADITIONAL, ENGLISH)

    const val DEFAULT = SYSTEM

    /** Unknown stored values (null, blank, garbage) mean SYSTEM. */
    fun normalize(stored: String?): String =
        if (stored in MODES) stored!! else DEFAULT

    /**
     * The language a system locale maps to when the user has not
     * picked one: zh-Hans / zh-CN -> Simplified, zh-Hant / zh-TW /
     * zh-HK -> Traditional, en -> English, anything else ->
     * English (the user's ruling: outside the three, default
     * English). A bare "zh" with no script or region is
     * Traditional — it is what the app shipped before, and a
     * bare tag carries no evidence for Simplified.
     */
    fun fromSystemLocale(locale: Locale?): String {
        if (locale == null) return ENGLISH
        val language = locale.language.lowercase()
        if (language != "zh") return ENGLISH
        val script = locale.script
        if (script.isNotEmpty()) {
            return if (script.equals("Hans", ignoreCase = true)) SIMPLIFIED
            else TRADITIONAL
        }
        return when (locale.country.uppercase()) {
            "CN", "SG" -> SIMPLIFIED
            "TW", "HK", "MO" -> TRADITIONAL
            else -> TRADITIONAL
        }
    }

    /**
     * The one decision: which language renders right now. A manual
     * choice wins; SYSTEM follows the system locale.
     */
    fun resolve(stored: String?, locale: Locale?): String =
        when (normalize(stored)) {
            SIMPLIFIED -> SIMPLIFIED
            TRADITIONAL -> TRADITIONAL
            ENGLISH -> ENGLISH
            else -> fromSystemLocale(locale)
        }
}
