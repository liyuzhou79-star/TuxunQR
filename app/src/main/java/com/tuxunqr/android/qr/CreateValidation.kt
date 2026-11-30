package com.tuxunqr.android.qr

/**
 * Instant, plain-language validation hints for the create form.
 * One pure place decides every hint so what the user reads under a
 * field and whether the generate button is enabled can never drift
 * apart: an [Hint.error] hint always blocks generation, an info
 * hint never does. Barcode, location and calendar-event fields
 * already validate through their own logic and are not repeated
 * here; this covers URL, Wi-Fi, phone, email, SMS and contact.
 */
object CreateValidation {

    data class Hint(val field: String, val message: String, val error: Boolean)

    private val PHONE_CHARS = Regex("^[+0-9][0-9\\-\\s()]*$")
    private val EMAIL_SHAPE = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    private fun phoneError(number: String): String? {
        val trimmed = number.trim()
        if (trimmed.isEmpty()) return null
        val digits = trimmed.count { it.isDigit() }
        return if (!PHONE_CHARS.matches(trimmed) || digits < 3) {
            "號碼只填數字、+、- 和空格，至少 3 位數字"
        } else {
            null
        }
    }

    private fun emailError(address: String): String? {
        val trimmed = address.trim()
        if (trimmed.isEmpty()) return null
        return if (!EMAIL_SHAPE.matches(trimmed)) {
            "郵箱格式看起來不對，要有 @ 和完整的域名"
        } else {
            null
        }
    }

    /**
     * [type] is the create-form type name (TEXT/URL/WIFI/CONTACT/
     * PHONE/EMAIL/SMS/…); [fields] carries the raw field values by
     * their form keys. Types without instant hints return empty.
     */
    fun hintsFor(type: String, fields: Map<String, String>): List<Hint> {
        fun field(key: String) = fields[key] ?: ""
        val hints = mutableListOf<Hint>()
        when (type) {
            "URL" -> {
                val url = field("url").trim()
                when {
                    url.isEmpty() -> hints += Hint(
                        "url", "不用自己寫 https://，生成時會自動補上", error = false
                    )
                    url.any { it.isWhitespace() } -> hints += Hint(
                        "url", "網址裡不能有空格", error = true
                    )
                    !url.startsWith("http://") && !url.startsWith("https://") &&
                        url.contains("://") -> hints += Hint(
                        "url", "這個開頭不常見，會按你寫的原樣生成", error = false
                    )
                }
            }
            "WIFI" -> {
                val password = field("wifiPassword")
                when (field("wifiSecurity")) {
                    "nopass" -> if (password.isNotEmpty()) {
                        hints += Hint(
                            "wifiPassword",
                            "加密方式選了「無密碼」，這一欄會被忽略，想用密碼請改回 WPA",
                            error = true
                        )
                    }
                    "WEP" -> if (password.isNotEmpty() &&
                        password.length != 5 && password.length != 13
                    ) {
                        hints += Hint(
                            "wifiPassword",
                            "WEP 密碼通常是 5 位或 13 位，你現在是 ${password.length} 位",
                            error = false
                        )
                    }
                    else -> if (password.isNotEmpty() && password.length < 8) {
                        hints += Hint(
                            "wifiPassword",
                            "WPA 密碼至少 8 位，你現在是 ${password.length} 位，這個碼掃了也連不上",
                            error = true
                        )
                    }
                }
            }
            "PHONE" -> phoneError(field("telNumber"))?.let {
                hints += Hint("telNumber", it, error = true)
            }
            "EMAIL" -> emailError(field("mailAddress"))?.let {
                hints += Hint("mailAddress", it, error = true)
            }
            "SMS" -> phoneError(field("smsNumber"))?.let {
                hints += Hint("smsNumber", it, error = true)
            }
            "CONTACT" -> {
                emailError(field("email"))?.let {
                    hints += Hint("email", it, error = true)
                }
                phoneError(field("phone"))?.let {
                    hints += Hint("phone", it, error = true)
                }
            }
        }
        return hints
    }
}
