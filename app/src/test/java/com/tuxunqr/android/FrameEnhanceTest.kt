package com.tuxunqr.android

import com.tuxunqr.android.qr.FrameEnhance
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import kotlin.random.Random

/**
 * v1.0.147: the decode-speed pass rewrote [FrameEnhance]'s two
 * operators with sliding windows and hoisted column geometry.
 * The rewrite is only allowed to be faster, never different:
 * both operators must stay byte-for-byte identical to the
 * original naive implementations, which live here as the
 * reference. Any future "optimisation" that changes one output
 * byte fails this test.
 */
class FrameEnhanceTest {

    /** The pre-v1.0.147 boxBlur3, verbatim. */
    private fun refBoxBlur3(src: ByteArray, width: Int, height: Int): ByteArray {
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

    /** The pre-v1.0.147 flatField, verbatim. */
    private fun refFlatField(src: ByteArray, width: Int, height: Int): ByteArray {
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

    private val sizes = listOf(
        1 to 1, 2 to 2, 3 to 3, 16 to 16, 17 to 5, 5 to 17,
        31 to 47, 63 to 127, 160 to 120
    )

    @Test
    fun boxBlur3MatchesTheNaiveOriginalByteForByte() {
        for ((w, h) in sizes) {
            for (seed in listOf(1, 7, 99)) {
                val rnd = Random(seed * 1000 + w * 31 + h)
                val src = ByteArray(w * h) { rnd.nextInt(256).toByte() }
                assertArrayEquals(
                    "boxBlur3 ${w}x$h seed=$seed",
                    refBoxBlur3(src, w, h),
                    FrameEnhance.boxBlur3(src, w, h)
                )
            }
        }
    }

    @Test
    fun flatFieldMatchesTheNaiveOriginalByteForByte() {
        for ((w, h) in sizes) {
            for (seed in listOf(1, 7, 99)) {
                val rnd = Random(seed * 1000 + w * 31 + h)
                val src = ByteArray(w * h) { rnd.nextInt(256).toByte() }
                assertArrayEquals(
                    "flatField ${w}x$h seed=$seed",
                    refFlatField(src, w, h),
                    FrameEnhance.flatField(src, w, h)
                )
            }
        }
    }

    @Test
    fun structuredFramesAlsoMatch() {
        // Flat, gradient and checkerboard frames: the shapes the
        // operators actually meet (shadow gradients, print).
        val w = 128
        val h = 96
        val frames = listOf(
            ByteArray(w * h) { 200.toByte() },
            ByteArray(w * h) { i -> (i % w * 255 / w).toByte() },
            ByteArray(w * h) { i ->
                if ((i % w / 8 + i / w / 8) % 2 == 0) 0 else 255.toByte()
            }
        )
        for ((index, src) in frames.withIndex()) {
            assertArrayEquals(
                "boxBlur3 structured $index",
                refBoxBlur3(src, w, h),
                FrameEnhance.boxBlur3(src, w, h)
            )
            assertArrayEquals(
                "flatField structured $index",
                refFlatField(src, w, h),
                FrameEnhance.flatField(src, w, h)
            )
        }
    }
}
