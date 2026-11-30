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
