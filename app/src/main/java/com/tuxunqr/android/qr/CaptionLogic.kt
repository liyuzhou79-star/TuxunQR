package com.tuxunqr.android.qr

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Geometry and text rules for the optional one-line caption printed
 * under a saved/shared code image. Pure JVM; the Android renderer
 * (CodeRender.withCaption) consumes exactly these numbers so the
 * layout the tests pin is the layout that ships. The caption band
 * only ever extends the image downward — it never overlaps the code
 * or its quiet zone.
 */
object CaptionLogic {

    const val MAX_CHARS = 40

    /** Single-line, trimmed, whitespace-collapsed, length-capped. */
    fun normalize(raw: String): String =
        raw.replace(Regex("\\s+"), " ").trim().take(MAX_CHARS).trim()

    fun hasCaption(raw: String): Boolean = normalize(raw).isNotEmpty()

    /** Caption type size scaled to the image width, kept legible. */
    fun textSizePx(imageWidthPx: Int): Float =
        (imageWidthPx / 16f).coerceIn(24f, 96f)

    /** Vertical padding above and below the caption line. */
    fun padPx(imageWidthPx: Int): Int = max(8, imageWidthPx / 24)

    /** Extra height the caption band adds below the code image. */
    fun bandHeightPx(imageWidthPx: Int, textSizePx: Float): Int =
        (textSizePx * 1.3f).roundToInt() + 2 * padPx(imageWidthPx)

    /** Final image height: unchanged without a caption. */
    fun outputHeightPx(codeHeightPx: Int, imageWidthPx: Int, rawCaption: String): Int =
        if (!hasCaption(rawCaption)) codeHeightPx
        else codeHeightPx + bandHeightPx(imageWidthPx, textSizePx(imageWidthPx))
}
