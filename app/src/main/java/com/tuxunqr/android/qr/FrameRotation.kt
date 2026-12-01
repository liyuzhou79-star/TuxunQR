package com.tuxunqr.android.qr

/**
 * Byte-level rotation of a tightly packed Y plane (v1.0.85).
 *
 * This exists because ZXing's PlanarYUVLuminanceSource cannot
 * rotate: it never overrides LuminanceSource.rotateCounterClockwise,
 * whose base implementation always throws. The camera path used
 * to call it anyway, so the ROTATED decode attempt died with an
 * exception on every full-plan frame and took the attempts
 * behind it (centre crop, inverted) down with it. Rotating the
 * bytes here and building a fresh source per orientation is the
 * same geometry with no throwing API involved. Pure JVM so the
 * geometry is unit-testable.
 */
object FrameRotation {

    /** A rotated frame: new tightly packed bytes and dimensions. */
    data class Rotated(val bytes: ByteArray, val width: Int, val height: Int) {
        override fun equals(other: Any?): Boolean =
            other is Rotated && width == other.width && height == other.height &&
                bytes.contentEquals(other.bytes)

        override fun hashCode(): Int =
            31 * (31 * bytes.contentHashCode() + width) + height
    }

    /**
     * Rotate [bytes] (row-major, [width] x [height]) 90 degrees
     * counter-clockwise. A source pixel (x, y) lands at
     * (y, width - 1 - x) in the (height x width) result.
     * A malformed buffer (size mismatch) comes back unchanged
     * rather than throwing: the caller treats it as one more
     * orientation that simply will not decode.
     */
    fun rotateCounterClockwise(bytes: ByteArray, width: Int, height: Int): Rotated {
        if (width <= 0 || height <= 0 || bytes.size != width * height) {
            return Rotated(bytes, width, height)
        }
        val out = ByteArray(bytes.size)
        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                out[y + (width - 1 - x) * height] = bytes[rowOff + x]
            }
        }
        return Rotated(out, height, width)
    }
}
