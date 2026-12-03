package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * Geometry for the scan page's freeze-frame confirmation
 * (v1.0.102): where a decoded code sits in its frame, and how
 * frame coordinates land on screen. Pure functions, pinned by
 * unit tests against the byte-level transforms they mirror
 * ([FrameRotation] / [FrameFlip]).
 *
 * Coordinate conventions match those transforms: continuous
 * image coordinates, origin top-left, x right, y down. The
 * quarter-turn formulas are the continuous forms of the
 * pixel-index mappings documented in [FrameRotation] (a
 * source pixel (x, y) lands at (y, width - 1 - x) after one
 * counter-clockwise turn), so a point carried through the
 * same number of turns as the bytes stays on the same pixel.
 */
object FreezeGeometry {

    /**
     * The marker position for one code: the average of its
     * decoder result points. A code with no reported points
     * falls back to the frame centre — the marker then says
     * "somewhere central", never a fabricated precise spot.
     */
    fun centerOf(
        points: List<Pair<Float, Float>>,
        frameWidth: Int,
        frameHeight: Int
    ): Pair<Float, Float> {
        if (points.isEmpty()) {
            return (frameWidth / 2f) to (frameHeight / 2f)
        }
        var sx = 0f
        var sy = 0f
        for ((x, y) in points) {
            sx += x
            sy += y
        }
        return (sx / points.size) to (sy / points.size)
    }

    /**
     * Map an image point to container pixels under crop-fill
     * (FILL_CENTER / ContentScale.Crop): the image is scaled
     * by the larger ratio so it covers the container, and the
     * overflow is cropped symmetrically. This is the same math
     * the camera preview's FILL_CENTER applies, so markers sit
     * where the code appears in the frozen image.
     */
    fun imageToContainer(
        x: Float,
        y: Float,
        imageWidth: Int,
        imageHeight: Int,
        containerWidth: Float,
        containerHeight: Float
    ): Pair<Float, Float> {
        if (imageWidth <= 0 || imageHeight <= 0) return 0f to 0f
        val scale = maxOf(
            containerWidth / imageWidth,
            containerHeight / imageHeight
        )
        val originX = (containerWidth - imageWidth * scale) / 2f
        val originY = (containerHeight - imageHeight * scale) / 2f
        return (originX + x * scale) to (originY + y * scale)
    }

    /**
     * Map an image point to container pixels under fit-centre
     * (ContentScale.Fit): the image is scaled by the smaller
     * ratio so it fits whole, centred with letterbox margins.
     * The gallery import picker (v1.0.143) shows the imported
     * picture this way — the whole picture must stay visible
     * for its markers to make sense, unlike the freeze frame's
     * crop-fill ([imageToContainer]).
     */
    fun imageToContainerFit(
        x: Float,
        y: Float,
        imageWidth: Int,
        imageHeight: Int,
        containerWidth: Float,
        containerHeight: Float
    ): Pair<Float, Float> {
        if (imageWidth <= 0 || imageHeight <= 0) return 0f to 0f
        val scale = minOf(
            containerWidth / imageWidth,
            containerHeight / imageHeight
        )
        val originX = (containerWidth - imageWidth * scale) / 2f
        val originY = (containerHeight - imageHeight * scale) / 2f
        return (originX + x * scale) to (originY + y * scale)
    }

    /**
     * Carry a point through [turns] counter-clockwise quarter
     * turns — the same transform [FrameRotation] applies to
     * the bytes — starting from an image of ([width] x
     * [height]). Used to upright freeze-frame points together
     * with their plane.
     */
    fun rotateCcwPoint(
        x: Float,
        y: Float,
        width: Int,
        height: Int,
        turns: Int
    ): Pair<Float, Float> {
        var px = x
        var py = y
        var w = width
        var h = height
        repeat(turns) {
            val nx = py
            val ny = w - px
            px = nx
            py = ny
            val t = w
            w = h
            h = t
        }
        return px to py
    }

    /**
     * Undo [turns] counter-clockwise quarter turns: a point
     * reported in an image that was rotated CCW that many
     * times (dimensions [rotatedWidth] x [rotatedHeight]) back
     * to the original image's coordinates. The exact inverse
     * of [rotateCcwPoint].
     */
    fun unrotateCcwPoint(
        x: Float,
        y: Float,
        rotatedWidth: Int,
        rotatedHeight: Int,
        turns: Int
    ): Pair<Float, Float> {
        var px = x
        var py = y
        var w = rotatedWidth
        var h = rotatedHeight
        repeat(turns) {
            val nx = h - py
            val ny = px
            px = nx
            py = ny
            val t = w
            w = h
            h = t
        }
        return px to py
    }

    /** Mirror a point horizontally in an image of [width]. */
    fun flipX(x: Float, width: Int): Float = width - x

    /**
     * The screen-reader label for one freeze-frame marker
     * (v1.0.118): every marker used to announce the same
     * 「選擇這個碼」, so with several codes on screen a TalkBack
     * user could not tell them apart. The label now names the
     * position in the set, the format, and whether this marker
     * is the selected one.
     */
    fun markerContentDescription(
        index: Int,
        total: Int,
        formatDisplayName: String,
        selected: Boolean,
        language: String = LanguageLogic.TRADITIONAL
    ): String {
        val base = if (total > 1) {
            tr("第 %s 個碼，共 %s 個，%s", language)
                .format(index + 1, total, formatDisplayName)
        } else {
            tr("這個碼，%s", language).format(formatDisplayName)
        }
        return if (selected) tr("%s，已選", language).format(base) else base
    }
}
