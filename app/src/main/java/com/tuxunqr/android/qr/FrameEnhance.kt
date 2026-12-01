package com.tuxunqr.android.qr

/**
 * Pixel-level preprocessing for the decode chains (v1.0.134,
 * screen-capture drill). Hand-written on the tightly packed
 * luminance plane — no image library — so the drill tests
 * exercise the exact bytes production decodes.
 *
 * The blur exists for moiré: the fine grating a phone camera
 * picks up from an LCD beats against the code's modules, and
 * a 3x3 box blur is what softens it enough for the half-size
 * decode look (QrCodec) to find the code again (measured QR
 * 0/6 -> 3/6 on the heaviest synthetic moiré; blur alone or
 * half-size alone both measured 0/6). The same blur at full
 * size is the measured rescue for low-resolution print
 * staircases (v1.0.135: 1D codes 0/6 -> 6/6).
 *
 * The flat-field correction exists for uneven light: a print
 * in shadow or a page with a crease multiplies the whole
 * tonal scale by a broad gradient, which defeats every
 * threshold that assumes one background. Dividing by a
 * heavily averaged copy of the frame itself flattens the
 * gradient back out (v1.0.135: shadowed and creased 1D codes
 * 0/6 -> 6/6).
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

    /**
     * Flat-field correction: estimate the background as a
     * 1/16-resolution box average, bilinearly upsampled, and
     * divide the frame by it, aiming the background at 180.
     * The denominator is floored at 40 so a genuinely black
     * region cannot blow up into noise. Cell boundaries are
     * proportional, so any frame size works; at sizes
     * divisible by 16 this is exactly the probe the print
     * drill measured.
     */
    fun flatField(src: ByteArray, width: Int, height: Int): ByteArray {
        if (width <= 0 || height <= 0 || src.size < width * height) {
            return src
        }
        val sw = (width / 16).coerceAtLeast(1)
        val sh = (height / 16).coerceAtLeast(1)
        val small = DoubleArray(sw * sh)
        for (cy in 0 until sh) {
            val y0 = cy * height / sh
            val y1 = (cy + 1) * height / sh
            for (cx in 0 until sw) {
                val x0 = cx * width / sw
                val x1 = (cx + 1) * width / sw
                var sum = 0L
                var n = 0
                for (y in y0 until y1) {
                    val rowBase = y * width
                    for (x in x0 until x1) {
                        sum += src[rowBase + x].toInt() and 0xFF
                        n++
                    }
                }
                small[cy * sw + cx] = if (n > 0) sum.toDouble() / n else 255.0
            }
        }
        val out = ByteArray(width * height)
        for (y in 0 until height) {
            val gy = (y.toDouble() * sh / height - 0.5)
                .coerceIn(0.0, (sh - 1).toDouble())
            val y0 = gy.toInt()
            val y1 = minOf(y0 + 1, sh - 1)
            val fy = gy - y0
            val rowBase = y * width
            for (x in 0 until width) {
                val gx = (x.toDouble() * sw / width - 0.5)
                    .coerceIn(0.0, (sw - 1).toDouble())
                val x0 = gx.toInt()
                val x1 = minOf(x0 + 1, sw - 1)
                val fx = gx - x0
                val top = small[y0 * sw + x0] +
                    (small[y0 * sw + x1] - small[y0 * sw + x0]) * fx
                val bot = small[y1 * sw + x0] +
                    (small[y1 * sw + x1] - small[y1 * sw + x0]) * fx
                val bg = top + (bot - top) * fy
                val denom = maxOf(bg, 40.0)
                val v = src[rowBase + x].toInt() and 0xFF
                out[rowBase + x] = (v * 180.0 / denom).toInt()
                    .coerceIn(0, 255).toByte()
            }
        }
        return out
    }
}
