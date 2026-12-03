package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * Home-page clipboard entry logic (v1.0.24): the entry recognises
 * an image in the clipboard as well as plain text. Pure JVM so the
 * routing rules are unit-testable; the Android side only probes
 * the clip description's MIME types (never the content — the actual
 * read happens only after the user taps).
 *
 * Priority (fixed in the design card): an image beats text when a
 * clip carries both — some apps attach a text note to a copied
 * image, but the user's intent is the picture.
 */
object ClipboardLogic {

    enum class Kind { IMAGE, TEXT, NONE }

    /**
     * Whether copying this content must be marked sensitive
     * (v1.0.191): Android's Secure Clipboard Handling guidance
     * says passwords and credentials copied to the clipboard
     * should be flagged ClipDescription.EXTRA_IS_SENSITIVE, or
     * the system shows the copied content in its confirmation
     * preview (Android 13+). Only structurally-known secrets
     * count: a WiFi entry whose password is non-blank, and a
     * login-authorisation code whose raw payload carries a
     * one-time login token. Everything else — including an
     * encrypted envelope (ciphertext is that code's public form)
     * and decrypted plaintext (opaque to us; covered by the
     * one-time unlock warning, v1.0.122) — is not flagged.
     */
    fun isSensitive(content: ScanContent): Boolean = when (content) {
        is ScanContent.Wifi -> !content.password.isNullOrBlank()
        is ScanContent.LoginAuth -> true
        else -> false
    }

    /** Route the entry: image first, then text, otherwise greyed. */
    fun kindFor(hasImage: Boolean, hasText: Boolean): Kind = when {
        hasImage -> Kind.IMAGE
        hasText -> Kind.TEXT
        else -> Kind.NONE
    }

    /** The entry's label for each state. */
    fun labelFor(
        kind: Kind,
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr(
        when (kind) {
            Kind.IMAGE -> "識別剪貼板裡的圖片"
            Kind.TEXT -> "從剪貼板製作"
            Kind.NONE -> "剪貼板沒有文字或圖片"
        },
        language
    )

    /** Shown when the clipboard image holds no recognisable code. */
    const val MSG_NO_CODE = "這張圖裡沒找到 QR 碼或條碼，換一張清楚一點的圖試試"

    /** Shown when the clipboard image cannot be read at all. */
    const val MSG_UNREADABLE = "讀不到這張圖，可以先把它存到相冊，再從相冊導入"

    /** [MSG_NO_CODE] in the display language. */
    fun noCodeMessage(
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr(MSG_NO_CODE, language)

    /** [MSG_UNREADABLE] in the display language. */
    fun unreadableMessage(
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr(MSG_UNREADABLE, language)
}
