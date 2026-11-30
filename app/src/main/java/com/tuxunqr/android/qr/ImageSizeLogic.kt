package com.tuxunqr.android.qr

/**
 * Save-size choices for generated code images. The on-screen
 * preview always renders at its native size; this only decides the
 * pixel size of the PNG written to Downloads. Pure JVM,
 * unit-testable.
 */
object ImageSizeLogic {

    val CHOICES = listOf(512, 1024, 2048)
    const val DEFAULT_SIZE = 1024

    /** Native barcode render size; saves keep this aspect ratio. */
    const val BARCODE_NATIVE_WIDTH = 960
    const val BARCODE_NATIVE_HEIGHT = 360

    /** Unknown sizes fall back to the default instead of breaking. */
    fun normalize(size: Int): Int = if (size in CHOICES) size else DEFAULT_SIZE

    /**
     * Output pixel dimensions for [format] at [size]: QR codes are
     * square at the chosen size; barcodes take the chosen width and
     * keep the native aspect ratio.
     */
    fun targetDimensions(format: String, size: Int): Pair<Int, Int> {
        val s = normalize(size)
        return if (format == "QR_CODE") {
            s to s
        } else {
            s to (s * BARCODE_NATIVE_HEIGHT / BARCODE_NATIVE_WIDTH)
        }
    }
}
