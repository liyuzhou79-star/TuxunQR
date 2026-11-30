package com.tuxunqr.android.qr

/**
 * Batch import from a text file (v1.0.37): the picked file's
 * lines join whatever is already in the batch box — importing
 * appends, it never wipes what the user typed. Line handling is
 * exactly the manual-input rule ([BatchGenerateLogic.splitLines]:
 * trimmed, blanks dropped) and the merged result obeys the same
 * per-batch cap ([BatchGenerateLogic.MAX_LINES]); lines past the
 * cap are dropped and reported as truncated so the UI can say so
 * instead of silently losing them.
 *
 * Pure JVM; the create screen only reads the file and renders
 * the outcome.
 */
object BatchImportLogic {

    /** Files larger than this are not plausible line lists. */
    const val MAX_FILE_BYTES = 512 * 1024

    data class Outcome(
        /** The batch box content after merging. */
        val text: String,
        /** Lines the file actually contributed. */
        val addedLines: Int,
        /** Lines in the box after merging. */
        val totalLines: Int,
        /** True when the cap dropped some of the file's lines. */
        val truncated: Boolean
    )

    fun merge(currentText: String, fileText: String): Outcome {
        val current = BatchGenerateLogic.splitLines(currentText)
        val incoming = BatchGenerateLogic.splitLines(fileText)
        val room = (BatchGenerateLogic.MAX_LINES - current.size).coerceAtLeast(0)
        val added = incoming.take(room)
        val merged = current + added
        return Outcome(
            text = merged.joinToString("\n"),
            addedLines = added.size,
            totalLines = merged.size,
            truncated = incoming.size > added.size
        )
    }
}
