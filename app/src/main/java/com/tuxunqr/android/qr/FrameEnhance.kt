package com.tuxunqr.android.qr

/**
 * Pixel-level preprocessing for the decode chains (v1.0.134,
 * screen-capture drill). Hand-written on the tightly packed
 * luminance plane — no image library — so the drill tests
 * exercise the exact bytes production decodes.
 *
 * The one operation here exists for moiré: the fine grating a
 * phone camera picks up from an LCD beats against the code's
 * modules, and a 3x3 box blur is what softens it enough for
 * the half-size decode look (QrCodec) to find the code again
 * (measured QR 0/6 -> 3/6 on the heaviest synthetic moiré;
 * blur alone or half-size alone both measured 0/6).
 */
object FrameEnhance {

    /** 3x3 box blur; edge pixels average their in-bounds neighbours. */
    fun boxBlur3(src: ByteArray, width: Int, height: Int): ByteArray {
        if (width <= 0 || height <= 0 || src.size < width * height) {
            return src
        }
        val out = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sum = 0
                var n = 0
                for (dy in -1..1) {
                    val yy = y + dy
                    if (yy < 0 || yy >= height) continue
                    val rowBase = yy * width
                    for (dx in -1..1) {
                        val xx = x + dx
                        if (xx < 0 || xx >= width) continue
                        sum += src[rowBase + xx].toInt() and 0xFF
                        n++
                    }
                }
                out[y * width + x] = (sum / n).toByte()
            }
        }
        return out
    }
}
