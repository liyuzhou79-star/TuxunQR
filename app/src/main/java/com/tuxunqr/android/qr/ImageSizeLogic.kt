package com.tuxunqr.android.qr

/**
 * Save-size choices for generated code images. The on-screen
 * preview always renders at its native size; this only decides the
 * pixel size of the PNG written to Downloads. Pure JVM,
 * unit-testable.
 *
 * Since v1.0.90 one-dimensional barcodes also carry a height tier:
 * the save size has always fixed a barcode's width (its height
 * followed the native aspect ratio), and the tier now scales that
 * height — shorter for compact labels, taller for print. QR codes
 * and the other 2D formats ignore the tier entirely.
 */
object ImageSizeLogic {

    val CHOICES = listOf(512, 1024, 2048)
    const val DEFAULT_SIZE = 1024

    /** Native barcode render size; saves keep this aspect ratio. */
    const val BARCODE_NATIVE_WIDTH = 960
    const val BARCODE_NATIVE_HEIGHT = 360

    // ---- Barcode height tiers (v1.0.90) ----

    const val HEIGHT_SHORT = "SHORT"
    const val HEIGHT_STANDARD = "STANDARD"
    const val HEIGHT_TALL = "TALL"
    const val DEFAULT_HEIGHT_TIER = HEIGHT_STANDARD

    val HEIGHT_TIERS = listOf(HEIGHT_SHORT, HEIGHT_STANDARD, HEIGHT_TALL)

    /** Native render heights per tier, at [BARCODE_NATIVE_WIDTH]. */
    private val NATIVE_HEIGHTS = mapOf(
        HEIGHT_SHORT to 240,
        HEIGHT_STANDARD to BARCODE_NATIVE_HEIGHT,
        HEIGHT_TALL to 600
    )

    /** The formats the height tier applies to (1D symbologies). */
    private val ONE_D_FORMATS = setOf(
        "CODE_128", "CODE_39", "CODE_93",
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "ITF", "CODABAR"
    )

    fun isOneDimensional(format: String?): Boolean = format in ONE_D_FORMATS

    /** Unknown tiers fall back to the standard height. */
    fun normalizeHeightTier(tier: String?): String =
        if (tier in HEIGHT_TIERS) tier!! else DEFAULT_HEIGHT_TIER

    /** Native pixel height of a 1D render at [tier]. */
    fun nativeHeight(tier: String?): Int =
        NATIVE_HEIGHTS.getValue(normalizeHeightTier(tier))

    /** Unknown sizes fall back to the default instead of breaking. */
    fun normalize(size: Int): Int = if (size in CHOICES) size else DEFAULT_SIZE

    /** Square 2D formats: their native render is a square, so
     *  saves must stay square. (Before v1.0.129 these fell into
     *  the barcode-ratio branch below and were squeezed to 8:3 —
     *  saved noise codes came out unreadable.) */
    private val SQUARE_FORMATS = setOf(
        "DATA_MATRIX", "AZTEC", NoiseCode.FORMAT_NAME
    )

    /**
     * Output pixel dimensions for [format] at [size]: QR codes
     * and the other square formats are square at the chosen size;
     * PDF417 keeps its native 2:1; barcodes take the chosen width
     * and a height from the native aspect ratio — for 1D formats
     * scaled by [heightTier] (the standard tier reproduces the
     * historical ratio exactly); anything else keeps the
     * historical ratio and ignores the tier.
     */
    fun targetDimensions(
        format: String,
        size: Int,
        heightTier: String? = DEFAULT_HEIGHT_TIER
    ): Pair<Int, Int> {
        val s = normalize(size)
        return if (format == "QR_CODE" || format in SQUARE_FORMATS) {
            s to s
        } else if (format == "PDF_417") {
            s to s / 2
        } else if (isOneDimensional(format)) {
            s to (s * nativeHeight(heightTier) / BARCODE_NATIVE_WIDTH)
        } else {
            s to (s * BARCODE_NATIVE_HEIGHT / BARCODE_NATIVE_WIDTH)
        }
    }
}
