package com.tuxunqr.android.qr

/**
 * Pure geometry for the distant-small-code pass (v1.0.31): when
 * the full frame does not decode, the centre of the frame —
 * where the viewfinder sits — is cropped out and decoded on
 * its own, which gives each module of a small, far-away code
 * more pixels. The crop is a centred square whose side is a
 * fraction of the frame's shorter side; every result is
 * clamped inside the frame, and frames too small to crop
 * fall back to the full frame.
 */
object CenterCropLogic {

    data class Rect(val left: Int, val top: Int, val width: Int, val height: Int)

    /** Frames with a shorter side below this are never cropped. */
    const val MIN_FRAME_SIDE = 8

    /** Default crop: the central square at half the shorter side. */
    const val CROP_FRACTION = 0.5

    fun centerRect(
        frameWidth: Int,
        frameHeight: Int,
        fraction: Double = CROP_FRACTION
    ): Rect {
        if (frameWidth <= 0 || frameHeight <= 0) {
            return Rect(0, 0, maxOf(frameWidth, 0), maxOf(frameHeight, 0))
        }
        val base = minOf(frameWidth, frameHeight)
        if (base < MIN_FRAME_SIDE) return Rect(0, 0, frameWidth, frameHeight)
        val side = (base * fraction.coerceIn(0.1, 1.0)).toInt()
            .coerceIn(1, base)
        return Rect(
            left = (frameWidth - side) / 2,
            top = (frameHeight - side) / 2,
            width = side,
            height = side
        )
    }
}
