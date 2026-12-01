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
     * Longest side a still image is decoded at (v1.0.149).
     * Source pictures arrive at full sensor size — 6000×4000 is
     * a 96 MB bitmap, 8160×6120 roughly 200 MB — while every
     * decode engine downstream works at most on a 1600 px
     * downscale plus native-resolution tiles. Decoding the
     * source at 4096 keeps at least 2.5× the main chain's
     * material for the tile rescue while bounding the bitmap a
     * user can be handed by their own photo library.
     */
    const val SOURCE_MAX_DIM = 4096

    /**
     * The size a source picture of [width]×[height] should be
     * decoded at: unchanged when already within [SOURCE_MAX_DIM]
     * on both sides, otherwise scaled down proportionally so the
     * longest side is exactly the cap (integer arithmetic, the
     * short side never rounds to zero). The three ImageDecoder
     * call sites (gallery, clipboard, shared-in) all size their
     * decode through here so the cap cannot drift between them.
     */
    fun sourceDecodeSize(width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return width to height
        val longest = maxOf(width, height)
        if (longest <= SOURCE_MAX_DIM) return width to height
        val shortest = minOf(width, height)
        val scaledShort =
            (shortest.toLong() * SOURCE_MAX_DIM / longest)
                .toInt().coerceAtLeast(1)
        return if (width >= height) {
            SOURCE_MAX_DIM to scaledShort
        } else {
            scaledShort to SOURCE_MAX_DIM
        }
    }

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

/**
 * The one routing rule for a single still picture held by the
 * user (v1.0.146): when the multi-code pass finds two or more
 * codes, the user picks one on the picture itself; with at most
 * one, the ordinary single-code result (or its absence) decides,
 * exactly as every still entry behaved before the picker
 * existed. Every single-picture entry — gallery import,
 * clipboard image, shared-in image — routes through here so the
 * rule cannot drift between them. Batch and continuous imports
 * never ask: they keep the one-code-per-picture rule pinned in
 * v1.0.144. Pure JVM, unit-testable.
 */
object MultiPickLogic {

    enum class Route { PICK, SINGLE, NONE }

    fun route(multiCount: Int, singleFound: Boolean): Route = when {
        multiCount >= 2 -> Route.PICK
        singleFound -> Route.SINGLE
        else -> Route.NONE
    }
}
