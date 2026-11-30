package com.tuxunqr.android.qr

/**
 * Where a code bitmap lands on a printed page. Pure arithmetic so
 * the print adapter stays a thin shell: the bitmap is scaled to fit
 * the page inside a uniform margin, aspect kept, centred. Upscaling
 * is allowed — a 320px QR must still print big and scannable.
 */
object PrintLayoutLogic {

    data class FitRect(val left: Int, val top: Int, val width: Int, val height: Int)

    fun fit(
        pageWidth: Int,
        pageHeight: Int,
        margin: Int,
        bitmapWidth: Int,
        bitmapHeight: Int
    ): FitRect {
        if (pageWidth <= 0 || pageHeight <= 0 || bitmapWidth <= 0 || bitmapHeight <= 0) {
            return FitRect(0, 0, 0, 0)
        }
        val safeMargin = margin.coerceIn(0, minOf(pageWidth, pageHeight) / 2)
        val availW = pageWidth - 2 * safeMargin
        val availH = pageHeight - 2 * safeMargin
        if (availW <= 0 || availH <= 0) return FitRect(0, 0, 0, 0)
        val scale = minOf(
            availW.toDouble() / bitmapWidth,
            availH.toDouble() / bitmapHeight
        )
        val width = (bitmapWidth * scale).toInt().coerceAtLeast(1)
        val height = (bitmapHeight * scale).toInt().coerceAtLeast(1)
        val left = (pageWidth - width) / 2
        val top = (pageHeight - height) / 2
        return FitRect(left, top, width, height)
    }
}
