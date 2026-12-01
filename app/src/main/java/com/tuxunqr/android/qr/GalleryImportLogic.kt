package com.tuxunqr.android.qr

/**
 * Multi-image gallery import planning: the user picks several
 * pictures at once, each is decoded on its own, and the results are
 * summarised. De-duplication follows the same rule as continuous
 * scanning ([BatchDeduper]): the same payload (text + format) is
 * only kept once, first occurrence wins. Pure JVM, unit-testable.
 */
object GalleryImportLogic {

    /** Cap on one import batch, matching the picker request. */
    const val MAX_IMAGES = 20

    /**
     * Whether a picture's shape matches the pre-v1.0.129 save
     * bug: square codes written to an 8:3 rectangle (ratio
     * ≈2.67 at every save size). The import-failure message uses
     * this to add one honest line for old noise-code images.
     * Since v1.0.129 the pixel chain stretches such a picture
     * back to a square and usually reads it (v1.0.137 measured
     * rescues up to 16:1 at tier 25), so a failure inside this
     * band means the copy is degraded beyond its shape; the
     * line now points at the two remaining ways out — point the
     * camera at the picture (the camera reads squeezes up to
     * 4:1 since v1.0.137), or regenerate the code. The band is
     * kept narrow so ordinary wide photos never trigger it.
     */
    fun looksLikeSquashedSave(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        val ratio = maxOf(width, height).toDouble() /
            minOf(width, height)
        return ratio in 2.4..2.9
    }

    data class Summary(
        /** Decoded codes that were kept, in pick order. */
        val kept: List<DecodedCode>,
        /** Pictures where no code was found. */
        val notFound: Int,
        /** Pictures dropped because the same code was already kept. */
        val duplicates: Int,
        /** Pictures processed in total. */
        val total: Int
    )

    /**
     * Summarise per-picture decode results ([null] = nothing found
     * in that picture). Duplicates are counted, never kept twice.
     */
    fun summarize(results: List<DecodedCode?>): Summary {
        val seen = HashSet<String>()
        val kept = ArrayList<DecodedCode>()
        var duplicates = 0
        var notFound = 0
        for (result in results) {
            if (result == null) {
                notFound++
                continue
            }
            val key = "${result.format}|${result.text}"
            if (!seen.add(key)) {
                duplicates++
                continue
            }
            kept.add(result)
        }
        return Summary(
            kept = kept,
            notFound = notFound,
            duplicates = duplicates,
            total = results.size
        )
    }
}
