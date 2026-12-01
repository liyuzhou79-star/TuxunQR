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

    /**
     * 3x3 box blur; edge pixels average their in-bounds
     * neighbours. Sliding-window form (v1.0.147, decode-speed
     * pass): a horizontal sliding sum per row, then a vertical
     * sliding sum over those. The window is a Cartesian product
     * of its x- and y-windows, so the neighbour count factorises
     * and every output byte is identical to the naive 9-tap
     * original — pinned byte-for-byte by FrameEnhanceTest.
     * Measured locally (JVM, interleaved A/B against the naive
     * form): about 65-70% of the original's time at 1280x720
     * and 1600x1200.
     */
    fun boxBlur3(src: ByteArray, width: Int, height: Int): ByteArray {
        if (width <= 0 || height <= 0 || src.size < width * height) {
            return src
        }
        // Horizontal pass: hSum[y][x] = sum of the in-bounds
        // x-1..x+1 window on row y; colCount[x] = its size.
        val hSum = IntArray(width * height)
        val colCount = IntArray(width)
        for (y in 0 until height) {
            val rowBase = y * width
            var sum = 0
            var cnt = 0
            val hi0 = minOf(1, width - 1)
            for (xx in 0..hi0) {
                sum += src[rowBase + xx].toInt() and 0xFF
                cnt++
            }
            for (x in 0 until width) {
                if (x > 0) {
                    val outX = x - 2
                    if (outX >= 0) {
                        sum -= src[rowBase + outX].toInt() and 0xFF
                        cnt--
                    }
                    val inX = x + 1
                    if (inX < width) {
                        sum += src[rowBase + inX].toInt() and 0xFF
                        cnt++
                    }
                }
                hSum[rowBase + x] = sum
                if (y == 0) colCount[x] = cnt
            }
        }
        // Vertical pass: one running sum per column, slid row
        // by row so every access stays row-major. The row
        // window size depends only on y; the 2D neighbour
        // count is colCount[x] * rowCount(y).
        val out = ByteArray(width * height)
        val vSum = IntArray(width)
        val hiRows = minOf(1, height - 1)
        for (yy in 0..hiRows) {
            val rb = yy * width
            for (x in 0 until width) {
                vSum[x] += hSum[rb + x]
            }
        }
        var rowCount = hiRows + 1
        for (y in 0 until height) {
            if (y > 0) {
                val outY = y - 2
                if (outY >= 0) {
                    val rb = outY * width
                    for (x in 0 until width) {
                        vSum[x] -= hSum[rb + x]
                    }
                    rowCount--
                }
                val inY = y + 1
                if (inY < height) {
                    val rb = inY * width
                    for (x in 0 until width) {
                        vSum[x] += hSum[rb + x]
                    }
                    rowCount++
                }
            }
            val rowBase = y * width
            for (x in 0 until width) {
                out[rowBase + x] = (vSum[x] / (colCount[x] * rowCount)).toByte()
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
        // The column geometry (gx, its cell pair and fraction)
        // is the same for every pixel in a column; the original
        // recomputed it per pixel (v1.0.147 hoists it — the
        // per-pixel double arithmetic itself is untouched, so
        // every output byte is unchanged; pinned by
        // FrameEnhanceTest).
        val colX0 = IntArray(width)
        val colX1 = IntArray(width)
        val colFx = DoubleArray(width)
        for (x in 0 until width) {
            val gx = (x.toDouble() * sw / width - 0.5)
                .coerceIn(0.0, (sw - 1).toDouble())
            val x0 = gx.toInt()
            colX0[x] = x0
            colX1[x] = minOf(x0 + 1, sw - 1)
            colFx[x] = gx - x0
        }
        val out = ByteArray(width * height)
        for (y in 0 until height) {
            val gy = (y.toDouble() * sh / height - 0.5)
                .coerceIn(0.0, (sh - 1).toDouble())
            val y0 = gy.toInt()
            val y1 = minOf(y0 + 1, sh - 1)
            val fy = gy - y0
            val rowBase = y * width
            val topRow = y0 * sw
            val botRow = y1 * sw
            for (x in 0 until width) {
                val x0 = colX0[x]
                val x1 = colX1[x]
                val fx = colFx[x]
                val top = small[topRow + x0] +
                    (small[topRow + x1] - small[topRow + x0]) * fx
                val bot = small[botRow + x0] +
                    (small[botRow + x1] - small[botRow + x0]) * fx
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
