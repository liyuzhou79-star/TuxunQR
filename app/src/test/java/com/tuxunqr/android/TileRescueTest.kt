package com.tuxunqr.android

import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.TileRescue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * v1.0.149: big-picture import — the source decode cap
 * ([GalleryImportLogic.sourceDecodeSize]) and the
 * native-resolution tile rescue ([TileRescue]). The end-to-end
 * drill replays the batch-49 bench geometry with production
 * functions: a photo-softened 160 px QR in the corner of a
 * 6000×4000 canvas is destroyed by the 1600 px downscale the
 * still chain works on, and found again by the first tile.
 */
class TileRescueTest {

    // ---------- source decode cap ----------

    @Test
    fun sourceSizeWithinCapUnchanged() {
        assertEquals(1600 to 1200, GalleryImportLogic.sourceDecodeSize(1600, 1200))
        assertEquals(4096 to 3000, GalleryImportLogic.sourceDecodeSize(4096, 3000))
        assertEquals(800 to 2000, GalleryImportLogic.sourceDecodeSize(800, 2000))
    }

    @Test
    fun sourceSizeLandscapeCapped() {
        // 6000x4000 -> longest side 4096, short side proportional.
        assertEquals(4096 to 2730, GalleryImportLogic.sourceDecodeSize(6000, 4000))
        // 8160x6120 (50 MP class) -> 4096x3072.
        assertEquals(4096 to 3072, GalleryImportLogic.sourceDecodeSize(8160, 6120))
    }

    @Test
    fun sourceSizePortraitCapped() {
        assertEquals(2730 to 4096, GalleryImportLogic.sourceDecodeSize(4000, 6000))
    }

    @Test
    fun sourceSizeExtremeShapesNeverZero() {
        assertEquals(4096 to 273, GalleryImportLogic.sourceDecodeSize(12000, 800))
        val (w, h) = GalleryImportLogic.sourceDecodeSize(100000, 10)
        assertEquals(4096, w)
        assertTrue("short side must not round to zero", h >= 1)
    }

    // ---------- tile geometry ----------

    @Test
    fun neededOnlyAboveDecodeCap() {
        assertTrue(!TileRescue.needed(1600, 1200))
        assertTrue(!TileRescue.needed(800, 1600))
        assertTrue(TileRescue.needed(1601, 100))
        assertTrue(TileRescue.needed(800, 2000))
    }

    @Test
    fun rectsSmallPictureIsSingleWholeRect() {
        assertEquals(
            listOf(TileRescue.Rect(0, 0, 1200, 900)),
            TileRescue.rects(1200, 900)
        )
        assertEquals(
            listOf(TileRescue.Rect(0, 0, 2048, 2048)),
            TileRescue.rects(2048, 2048)
        )
        assertTrue(TileRescue.rects(0, 100).isEmpty())
    }

    @Test
    fun rectsCappedPhotoIsSixTiles() {
        // The biggest picture the source cap lets through.
        val rects = TileRescue.rects(4096, 2731)
        assertEquals(6, rects.size)
        for (r in rects) {
            assertTrue(r.width in 1..TileRescue.TILE_SIZE)
            assertTrue(r.height in 1..TileRescue.TILE_SIZE)
            assertTrue(r.x + r.width <= 4096)
            assertTrue(r.y + r.height <= 2731)
        }
    }

    @Test
    fun rectsCoverEveryPixel() {
        val w = 5000
        val h = 3333
        val rects = TileRescue.rects(w, h)
        fun covered(x: Int, y: Int) = rects.any { r ->
            x >= r.x && x < r.x + r.width && y >= r.y && y < r.y + r.height
        }
        // Corners, seam candidates and a coarse sampling grid.
        assertTrue(covered(0, 0))
        assertTrue(covered(w - 1, 0))
        assertTrue(covered(0, h - 1))
        assertTrue(covered(w - 1, h - 1))
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                assertTrue("pixel ($x,$y) uncovered", covered(x, y))
                x += 37
            }
            y += 37
        }
    }

    // ---------- point mapping ----------

    @Test
    fun mapPointScalesTileSpaceIntoDisplaySpace() {
        // Source 4000x2000 displayed at 1600x800 (uniform 0.4).
        val tile = TileRescue.Rect(1000, 500, 2048, 1500)
        val (dx, dy) = TileRescue.mapPoint(
            100f, 50f, tile, 4000, 2000, 1600, 800
        )
        assertTrue(abs(dx - 440f) < 0.01f)
        assertTrue(abs(dy - 220f) < 0.01f)
        // Tile origin maps to its scaled source position.
        val (ox, oy) = TileRescue.mapPoint(
            0f, 0f, tile, 4000, 2000, 1600, 800
        )
        assertTrue(abs(ox - 400f) < 0.01f)
        assertTrue(abs(oy - 200f) < 0.01f)
    }

    // ---------- end-to-end drill (bench geometry) ----------

    private val white = 0xFFFFFFFF.toInt()

    /** Two 3x3 box-blur passes over a square patch of the canvas
     *  (the photo softness the bench measured with); blank canvas
     *  outside the patch is unaffected by blurring white. */
    private fun softenPatch(
        img: IntArray, w: Int, x0: Int, y0: Int, size: Int
    ) {
        var cur = IntArray(size * size) { i ->
            val x = x0 + i % size
            val y = y0 + i / size
            (img[y * w + x] shr 16) and 0xFF
        }
        repeat(2) {
            val out = IntArray(cur.size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    var sum = 0
                    var n = 0
                    for (dy in -1..1) for (dx in -1..1) {
                        val xx = x + dx
                        val yy = y + dy
                        if (xx in 0 until size && yy in 0 until size) {
                            sum += cur[yy * size + xx]
                            n++
                        }
                    }
                    out[y * size + x] = sum / n
                }
            }
            cur = out
        }
        for (i in cur.indices) {
            val v = cur[i]
            val x = x0 + i % size
            val y = y0 + i / size
            img[y * w + x] =
                (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
    }

    private fun bilinearDown(
        src: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        val xRatio = sw.toDouble() / dw
        val yRatio = sh.toDouble() / dh
        for (y in 0 until dh) {
            val sy = (y + 0.5) * yRatio - 0.5
            val yy0 = sy.toInt().coerceIn(0, sh - 1)
            val yy1 = (yy0 + 1).coerceAtMost(sh - 1)
            val fy = (sy - yy0).coerceIn(0.0, 1.0)
            for (x in 0 until dw) {
                val sx = (x + 0.5) * xRatio - 0.5
                val xx0 = sx.toInt().coerceIn(0, sw - 1)
                val xx1 = (xx0 + 1).coerceAtMost(sw - 1)
                val fx = (sx - xx0).coerceIn(0.0, 1.0)
                fun ch(c: Int, shift: Int) = (c shr shift) and 0xFF
                var px = 0
                for (shift in intArrayOf(24, 16, 8, 0)) {
                    val v00 = ch(src[yy0 * sw + xx0], shift).toDouble()
                    val v10 = ch(src[yy0 * sw + xx1], shift).toDouble()
                    val v01 = ch(src[yy1 * sw + xx0], shift).toDouble()
                    val v11 = ch(src[yy1 * sw + xx1], shift).toDouble()
                    val v = (v00 * (1 - fx) + v10 * fx) * (1 - fy) +
                        (v01 * (1 - fx) + v11 * fx) * fy
                    px = px or (v.toInt().coerceIn(0, 255) shl shift)
                }
                out[y * dw + x] = px
            }
        }
        return out
    }

    private fun bigCanvasWithCornerCode(): IntArray {
        val w = 6000
        val h = 4000
        val text = "https://example.com/big-image-bench"
        val img = IntArray(w * h) { white }
        val code = QrCodec.matrixToPixels(QrCodec.encodeQrMatrix(text, 160))
        for (y in 0 until 160) {
            for (x in 0 until 160) {
                img[(200 + y) * w + (200 + x)] = code[y * 160 + x]
            }
        }
        softenPatch(img, w, 100, 100, 1000)
        return img
    }

    @Test
    fun smallSoftCornerCodeMissesDownscaleAndHitsTile() {
        val w = 6000
        val h = 4000
        val img = bigCanvasWithCornerCode()
        // The production premise: the 1600 px downscale the
        // still chain works on cannot see this code at all.
        val small = bilinearDown(img, w, h, 1600, 1066)
        assertNull(
            "premise: downscaled chain must miss the soft corner code",
            QrCodec.decodeFromPixels(small, 1600, 1066)
        )
        assertTrue(
            "premise: multi pass on the downscale must miss too",
            QrCodec.decodeMultipleFromPixels(small, 1600, 1066).isEmpty()
        )
        // The rescue: production tile geometry, same pixel chain
        // per tile, first hit wins — exactly QrAndroid's order.
        var hitText: String? = null
        for (rect in TileRescue.rects(w, h)) {
            val tile = IntArray(rect.width * rect.height)
            for (y in 0 until rect.height) {
                System.arraycopy(
                    img, (rect.y + y) * w + rect.x,
                    tile, y * rect.width, rect.width
                )
            }
            val hit = QrCodec.decodeFromPixels(tile, rect.width, rect.height)
            if (hit != null) {
                hitText = hit.text
                break
            }
        }
        assertEquals("https://example.com/big-image-bench", hitText)
    }

    @Test
    fun tileHitPointsMapOntoTheCodeInDisplaySpace() {
        val w = 6000
        val h = 4000
        val img = bigCanvasWithCornerCode()
        val first = TileRescue.rects(w, h).first()
        val tile = IntArray(first.width * first.height)
        for (y in 0 until first.height) {
            System.arraycopy(
                img, (first.y + y) * w + first.x,
                tile, y * first.width, first.width
            )
        }
        val codes = QrCodec.decodeMultipleFromPixels(
            tile, first.width, first.height
        )
        assertEquals(1, codes.size)
        val code = codes.single()
        assertNotNull(code)
        assertTrue(code.points.isNotEmpty())
        // Map every point into the 1600x1066 display space: the
        // code sits at source (200..360, 200..360), i.e. display
        // (53..96, 53..96); mapped points must land on it.
        for ((px, py) in code.points) {
            val (dx, dy) = TileRescue.mapPoint(
                px, py, first, w, h, 1600, 1066
            )
            assertTrue("mapped x $dx off the code", dx in 40f..110f)
            assertTrue("mapped y $dy off the code", dy in 40f..110f)
        }
    }
}
