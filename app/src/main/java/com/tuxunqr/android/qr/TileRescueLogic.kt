package com.tuxunqr.android.qr

/**
 * Native-resolution tile rescue for big still pictures
 * (v1.0.149). The still decode chain works on a downscale of at
 * most [DECODE_MAX_DIM] px on a side — fast, and plenty for a
 * code that fills a normal share of the frame. Measured on a
 * photo-softened synthetic 6000×4000 canvas (local JVM bench,
 * batch-49 design card): a code occupying ~2.7% of the frame
 * width in a corner is destroyed by that downscale, while the
 * same pixels cut into native-resolution tiles decode fine.
 *
 * So when the downscaled chain finds nothing (single decode) or
 * may have missed a small code (multi decode), the source
 * picture is cut into overlapping tiles and each tile is fed to
 * the very same engines at native resolution. This object is
 * the pure geometry: which tiles, and how a point found inside
 * a tile lands in the displayed (downscaled) bitmap's
 * coordinates for the multi-code picker. Pure JVM,
 * unit-testable; the Bitmap work lives in [QrAndroid].
 */
object TileRescue {

    /** The still chain's downscale cap, mirrored from QrAndroid. */
    const val DECODE_MAX_DIM = 1600

    /** Tile edge: big enough to hold a whole small code plus
     *  context, small enough to bound one tile's pixel copy. */
    const val TILE_SIZE = 2048

    /** Overlap between neighbouring tiles, so a code straddling
     *  a seam is whole inside at least one tile (any code up to
     *  this many px across is guaranteed a whole tile). */
    const val TILE_OVERLAP = 320

    /** One tile of the source picture, in source coordinates. */
    data class Rect(val x: Int, val y: Int, val width: Int, val height: Int)

    /** Whether a picture of this shape can hold detail the
     *  downscaled chain would throw away. */
    fun needed(width: Int, height: Int): Boolean =
        maxOf(width, height) > DECODE_MAX_DIM

    /**
     * Covering tiles for a [width]×[height] picture: every pixel
     * belongs to at least one tile, tiles never leave the frame,
     * and a picture no bigger than one tile gets exactly one
     * tile — itself. Origins step by TILE_SIZE − TILE_OVERLAP;
     * the last tile in a row/column is flush with the far edge
     * (clamped back, possibly overlapping more, never less).
     */
    fun rects(width: Int, height: Int): List<Rect> {
        if (width <= 0 || height <= 0) return emptyList()
        val xs = origins(width)
        val ys = origins(height)
        val out = ArrayList<Rect>(xs.size * ys.size)
        for (y in ys) {
            for (x in xs) {
                out += Rect(
                    x, y,
                    minOf(TILE_SIZE, width - x),
                    minOf(TILE_SIZE, height - y)
                )
            }
        }
        return out
    }

    private fun origins(length: Int): List<Int> {
        if (length <= TILE_SIZE) return listOf(0)
        val step = TILE_SIZE - TILE_OVERLAP
        val out = ArrayList<Int>()
        var o = 0
        while (true) {
            out += o
            if (o + TILE_SIZE >= length) break
            o = minOf(o + step, length - TILE_SIZE)
        }
        return out
    }

    /**
     * Map a point found at ([px], [py]) inside [tile] of the
     * source picture into the displayed bitmap's coordinates
     * (the multi picker displays the ≤[DECODE_MAX_DIM]
     * downscale; its markers live in that space).
     */
    fun mapPoint(
        px: Float,
        py: Float,
        tile: Rect,
        sourceWidth: Int,
        sourceHeight: Int,
        displayWidth: Int,
        displayHeight: Int
    ): Pair<Float, Float> {
        val sx = tile.x + px
        val sy = tile.y + py
        return (sx * displayWidth / sourceWidth) to
            (sy * displayHeight / sourceHeight)
    }
}
