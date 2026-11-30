package com.tuxunqr.android.data

/**
 * History-entry notes (v1.0.51): one place decides how a note is
 * stored and how it is shown in the history list, so the editor,
 * the result page and the list can never drift apart. Pure
 * functions; the screens only render what these return.
 */
object NoteLogic {

    /** Notes are a reminder, not an essay: 200 characters is plenty. */
    const val MAX_CHARS = 200

    /**
     * The stored shape of a note: ends trimmed, capped at
     * [MAX_CHARS]. Internal line breaks survive — a note may be a
     * couple of short lines. Saving a blank (or all-whitespace)
     * note stores "", which is exactly "no note".
     */
    fun normalize(raw: String): String = raw.trim().take(MAX_CHARS)

    /** True when the entry carries a note worth showing. */
    fun hasNote(note: String): Boolean = note.isNotBlank()

    /**
     * The history list's one-line shape: line breaks and runs of
     * whitespace collapse to single spaces so a multi-line note
     * still reads as one tidy line under the entry.
     */
    fun listLine(note: String): String =
        note.replace(Regex("\\s+"), " ").trim()
}
