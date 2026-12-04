package com.tuxunqr.android.data

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.qr.FormatNames
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Export formatting (CSV / TXT) for history entries and for a
 * continuous-scan batch. One row model and one pair of formatting
 * functions serve both: callers only assemble [ExportRow]s, so the
 * exact output shape can never drift between the two exports.
 * Pure functions, unit-testable; the UI only writes the resulting
 * text to the document the user picked.
 */
object HistoryExport {

    /** One exportable row: the fields every export prints. */
    data class ExportRow(
        val kind: String,
        val format: String?,
        val content: String,
        val timestamp: Long,
        val favorite: Boolean = false,
        /** The entry's note (v1.0.52); batch rows never have one. */
        val note: String = ""
    )

    fun rowsOf(entries: List<HistoryEntry>): List<ExportRow> = entries.map {
        ExportRow(it.kind, it.format, it.content, it.timestamp, it.favorite, it.note)
    }

    /** Which slice of the history an export writes. */
    enum class ExportScope { ALL, FILTERED, SELECTED }

    /**
     * The multi-select slice (v1.0.96): the checked entries of
     * the visible list, in the list's own display order (the
     * order HistoryLogic.filter produced — pinned group first,
     * sort included). Ids in [selectedIds] that are no longer
     * visible (the filter changed after checking) are ignored,
     * never pulled back in.
     */
    fun selectedRows(
        visible: List<HistoryEntry>,
        selectedIds: Set<Long>
    ): List<ExportRow> {
        if (selectedIds.isEmpty()) return emptyList()
        return rowsOf(visible.filter { it.id in selectedIds })
    }

    /**
     * Rows for one export: ALL takes the full history in store
     * order; FILTERED takes the page's currently visible list —
     * the very list HistoryLogic.filter produced for the screen,
     * so what the user sees is exactly what gets exported, in the
     * same order (sort included). SELECTED takes the checked
     * subset of that visible list, same order.
     */
    fun rowsForScope(
        entries: List<HistoryEntry>,
        visible: List<HistoryEntry>,
        scope: ExportScope,
        selectedIds: Set<Long> = emptySet()
    ): List<ExportRow> = when (scope) {
        ExportScope.ALL -> rowsOf(entries)
        ExportScope.FILTERED -> rowsOf(visible)
        ExportScope.SELECTED -> selectedRows(visible, selectedIds)
    }

    /** TXT header for a history export of [count] rows. */
    fun txtHeader(
        count: Int,
        language: String = LanguageLogic.TRADITIONAL
    ): String = tr("TuxunQR 歷史記錄（共 %s 條）", language).format(count)

    /**
     * The full document text for [ext] ("csv" / "txt") over rows
     * already chosen by scope — formatting never forks by scope.
     */
    fun textFor(
        ext: String,
        rows: List<ExportRow>,
        language: String = LanguageLogic.TRADITIONAL
    ): String =
        if (ext == "csv") {
            formatCsvRows(rows, language)
        } else {
            formatTxtRows(rows, txtHeader(rows.size, language), language)
        }

    private fun timeText(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestamp))

    private fun kindLabel(
        kind: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String =
        if (kind == HistoryEntry.KIND_CREATE) {
            tr("製作", language)
        } else {
            tr("掃描", language)
        }

    /**
     * One CSV cell: always quoted, inner quotes doubled (RFC 4180).
     * A value whose first non-blank character is one of = + - @
     * gains a leading apostrophe (v1.0.162): spreadsheet apps would
     * otherwise run such a cell as a formula, and scanned content
     * is untrusted by definition — a planted code could otherwise
     * fire when the user opens their own export. Blank here
     * includes a leading line break (v1.0.234): a scanned
     * "\n=HYPERLINK(…)" starts with a newline, not with "=", and
     * used to slip through unguarded. Excel / Sheets
     * render the apostrophe-prefixed cell as plain text without
     * showing the mark; plain-text parsers do show it. That visible
     * mark on those rare cells is the accepted cost — the export is
     * a leaf document (the app never reads CSV back), and silently
     * executing beats silently altering.
     */
    private fun csvCell(value: String): String {
        val guarded = if (needsFormulaGuard(value)) "'$value" else value
        return "\"" + guarded.replace("\"", "\"\"") + "\""
    }

    private fun needsFormulaGuard(value: String): Boolean {
        val t = value.trimStart(' ', '\t', '\r', '\n')
        return t.isNotEmpty() && t[0] in "=+-@"
    }

    /** CSV with a header row; every cell quoted, so any content is safe. */
    fun formatCsv(
        entries: List<HistoryEntry>,
        language: String = LanguageLogic.TRADITIONAL
    ): String = formatCsvRows(rowsOf(entries), language)

    fun formatCsvRows(
        rows: List<ExportRow>,
        language: String = LanguageLogic.TRADITIONAL
    ): String {
        // The 備註 column only exists when at least one row in
        // this export actually has a note (v1.0.52): an export of
        // note-less entries stays byte-identical to the old shape.
        val withNotes = rows.any { it.note.isNotBlank() }
        val sb = StringBuilder()
        // UTF-8 BOM (v1.0.162): without it Excel opens the file in
        // the local ANSI code page and every Chinese character is
        // mojibake. The BOM is part of the CSV document only — the
        // TXT export deliberately has none (its readers detect
        // UTF-8, and a stray BOM can surface as a glyph there).
        sb.append('\uFEFF')
        sb.append(tr("類型,格式,內容,時間,收藏", language))
        if (withNotes) sb.append(tr(",備註", language))
        sb.append('\n')
        for (row in rows) {
            sb.append(csvCell(kindLabel(row.kind, language))).append(',')
                .append(csvCell(FormatNames.displayName(row.format, language))).append(',')
                .append(csvCell(row.content)).append(',')
                .append(csvCell(timeText(row.timestamp))).append(',')
                .append(csvCell(if (row.favorite) tr("是", language) else tr("否", language)))
            if (withNotes) {
                sb.append(',').append(csvCell(row.note))
            }
            sb.append('\n')
        }
        return sb.toString()
    }

    /** Human-readable TXT: one block per entry. */
    fun formatTxt(
        entries: List<HistoryEntry>,
        language: String = LanguageLogic.TRADITIONAL
    ): String =
        formatTxtRows(rowsOf(entries), txtHeader(entries.size, language), language)

    fun formatTxtRows(
        rows: List<ExportRow>,
        header: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String {
        val sb = StringBuilder()
        sb.append(header).append('\n')
        for (row in rows) {
            sb.append("\n———\n")
            sb.append(tr("類型：", language)).append(kindLabel(row.kind, language))
                .append(" · ").append(FormatNames.displayName(row.format, language))
                .append(" · ").append(timeText(row.timestamp))
            if (row.favorite) sb.append(tr(" · 已收藏", language))
            sb.append('\n')
            sb.append(row.content).append('\n')
            // A note rides right under its content (v1.0.52);
            // note-less blocks stay byte-identical to before.
            if (row.note.isNotBlank()) {
                sb.append(tr("備註：", language)).append(row.note).append('\n')
            }
        }
        return sb.toString()
    }

    /** Suggested export file name, e.g. tuxunqr-history-20251130-204501.csv */
    fun exportFileName(nowMs: Long, extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return "tuxunqr-history-$stamp.$extension"
    }

    /** Suggested file name for a continuous-scan batch export. */
    fun batchFileName(nowMs: Long, extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return "tuxunqr-batch-$stamp.$extension"
    }
}
