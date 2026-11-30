package com.tuxunqr.android.qr

/**
 * System-share entry logic: another app shares an image or plain
 * text into TuxunQR (ACTION_SEND). Pure JVM so the routing rules
 * are unit-testable; the Android side only extracts the extras.
 *
 * Priority (fixed in the v1.0.8 design card): an image beats text
 * when an intent carries both — the image is the clearer intent to
 * recognise something. Incoming text beats the saved create draft
 * for the text field only; every other field still comes from the
 * draft.
 */
object ShareLogic {

    enum class Kind { IMAGE, TEXT, NONE }

    /** Shared text longer than this is truncated before prefill. */
    const val MAX_TEXT_LENGTH = 4000

    /** Trim shared text; blank counts as no text at all. */
    fun cleanText(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return if (trimmed.length > MAX_TEXT_LENGTH) {
            trimmed.substring(0, MAX_TEXT_LENGTH)
        } else {
            trimmed
        }
    }

    /** Route a share: image first, then text, otherwise nothing. */
    fun resolve(hasImage: Boolean, cleanedText: String?): Kind = when {
        hasImage -> Kind.IMAGE
        cleanedText != null -> Kind.TEXT
        else -> Kind.NONE
    }
}
