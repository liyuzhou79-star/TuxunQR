package com.tuxunqr.android.qr

/**
 * Byte-level horizontal flip (mirror) of a tightly packed Y
 * plane (v1.0.88).
 *
 * Measured background: of the twelve formats this app reads,
 * ten decode mirrored images natively in ZXing (QR via its
 * format information, 1D symbologies via the reader's reversed
 * row pass, Aztec natively). Data Matrix and PDF417 do not —
 * a mirrored sample decodes to null and only reads after a
 * horizontal flip. This is the flip, in the same style as
 * [FrameRotation]: pure JVM, malformed buffers come back
 * unchanged instead of throwing.
 */
object FrameFlip {

    /**
     * Mirror [bytes] (row-major, [width] x [height]) left-right.
     * Dimensions do not change. A malformed buffer (size
     * mismatch) comes back unchanged rather than throwing: the
     * caller treats it as one more image that will not decode.
     */
    fun flipHorizontal(bytes: ByteArray, width: Int, height: Int): FrameRotation.Rotated {
        if (width <= 0 || height <= 0 || bytes.size != width * height) {
            return FrameRotation.Rotated(bytes, width, height)
        }
        val out = ByteArray(bytes.size)
        for (y in 0 until height) {
            val rowOff = y * width
            for (x in 0 until width) {
                out[rowOff + (width - 1 - x)] = bytes[rowOff + x]
            }
        }
        return FrameRotation.Rotated(out, width, height)
    }
}
