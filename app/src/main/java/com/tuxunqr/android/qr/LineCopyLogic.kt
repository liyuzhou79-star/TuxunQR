package com.tuxunqr.android.qr

/**
 * Line-by-line copy for multi-line text results: the result page
 * shows one tappable card per line so the user can copy exactly
 * the line they need instead of the whole blob. Pure JVM; the
 * screen only renders what this returns.
 */
object LineCopyLogic {

    /** Most lines listed; anything beyond is left to copy-all. */
    const val MAX_LINES = 50

    /** Preview length in the row card; the copy itself is never cut. */
    const val PREVIEW_CHARS = 60

    /** One kept line: [number] is 1-based over kept lines only. */
    data class Line(val number: Int, val full: String, val preview: String)

    /**
     * Kept lines of [raw]: split on \n (a trailing \r goes with
     * it), blank lines (empty after trim) dropped without taking a
     * number, order preserved. Each kept line's full text is the
     * original line untouched — copying must be verbatim.
     */
    fun keptLines(raw: String): List<String> =
        raw.split('\n')
            .map { it.removeSuffix("\r") }
            .filter { it.isNotBlank() }

    /** True when the 分行複製 section should appear at all. */
    fun hasMultipleLines(raw: String): Boolean = keptLines(raw).size >= 2

    /** Display rows, capped at [MAX_LINES]. */
    fun linesOf(raw: String): List<Line> =
        keptLines(raw).take(MAX_LINES).mapIndexed { index, line ->
            Line(
                number = index + 1,
                full = line,
                preview = if (line.length > PREVIEW_CHARS) {
                    line.take(PREVIEW_CHARS) + "…"
                } else {
                    line
                }
            )
        }

    /** How many kept lines [linesOf] did not list (0 when all fit). */
    fun overflowCount(raw: String): Int =
        (keptLines(raw).size - MAX_LINES).coerceAtLeast(0)
}
