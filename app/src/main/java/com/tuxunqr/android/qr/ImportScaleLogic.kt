package com.tuxunqr.android.qr

/**
 * The size a still picture is decoded at on import
 * (v1.0.149/v1.0.200). The two still entry points
 * ([QrAndroid.decodeBitmap] and [QrAndroid.decodeBitmapMulti])
 * both downscale very large pictures before any engine sees
 * them, and both must use the same arithmetic — it used to
 * live inline in both places, so a drift in one would
 * silently change what the other decodes. Pure JVM,
 * unit-testable; the Android callers only feed the numbers
 * into Bitmap.createScaledBitmap (filter=true, bilinear).
 *
 * The cap is 1600 on the longest side: the native reader
 * works on the downscaled picture, while the tile rescue
 * (.149) keeps native-resolution material for small codes
 * the downscale destroyed.
 */
object ImportScaleLogic {

    /** Longest side a still picture is decoded at. */
    const val MAX_DIM = 1600

    /**
     * The size a [width]×[height] picture should be decoded
     * at: unchanged when already within [MAX_DIM] on both
     * sides, otherwise scaled down proportionally so the
     * longest side is exactly the cap (the same float
     * division and truncation the Android callers used
     * inline, so the numbers are bit-identical).
     */
    fun importSize(width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return width to height
        val scale = maxOf(width, height).toFloat() / MAX_DIM
        return if (scale > 1f) {
            (width / scale).toInt() to (height / scale).toInt()
        } else {
            width to height
        }
    }
}
