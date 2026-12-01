package com.tuxunqr.android.data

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
    fun txtHeader(count: Int): String = "TuxunQR 歷史記錄（共 $count 條）"

    /**
     * The full document text for [ext] ("csv" / "txt") over rows
     * already chosen by scope — formatting never forks by scope.
     */
    fun textFor(ext: String, rows: List<ExportRow>): String =
        if (ext == "csv") {
            formatCsvRows(rows)
        } else {
            formatTxtRows(rows, txtHeader(rows.size))
        }

    private fun timeText(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestamp))

    private fun kindLabel(kind: String): String =
        if (kind == HistoryEntry.KIND_CREATE) "製作" else "掃描"

    private fun csvCell(value: String): String =
        "\"" + value.replace("\"", "\"\"") + "\""

    /** CSV with a header row; every cell quoted, so any content is safe. */
    fun formatCsv(entries: List<HistoryEntry>): String = formatCsvRows(rowsOf(entries))

    fun formatCsvRows(rows: List<ExportRow>): String {
        // The 備註 column only exists when at least one row in
        // this export actually has a note (v1.0.52): an export of
        // note-less entries stays byte-identical to the old shape.
        val withNotes = rows.any { it.note.isNotBlank() }
        val sb = StringBuilder()
        sb.append("類型,格式,內容,時間,收藏")
        if (withNotes) sb.append(",備註")
        sb.append('\n')
        for (row in rows) {
            sb.append(csvCell(kindLabel(row.kind))).append(',')
                .append(csvCell(FormatNames.displayName(row.format))).append(',')
                .append(csvCell(row.content)).append(',')
                .append(csvCell(timeText(row.timestamp))).append(',')
                .append(csvCell(if (row.favorite) "是" else "否"))
            if (withNotes) {
                sb.append(',').append(csvCell(row.note))
            }
            sb.append('\n')
        }
        return sb.toString()
    }

    /** Human-readable TXT: one block per entry. */
    fun formatTxt(entries: List<HistoryEntry>): String =
        formatTxtRows(rowsOf(entries), txtHeader(entries.size))

    fun formatTxtRows(rows: List<ExportRow>, header: String): String {
        val sb = StringBuilder()
        sb.append(header).append('\n')
        for (row in rows) {
            sb.append("\n———\n")
            sb.append("類型：").append(kindLabel(row.kind))
                .append(" · ").append(FormatNames.displayName(row.format))
                .append(" · ").append(timeText(row.timestamp))
            if (row.favorite) sb.append(" · 已收藏")
            sb.append('\n')
            sb.append(row.content).append('\n')
            // A note rides right under its content (v1.0.52);
            // note-less blocks stay byte-identical to before.
            if (row.note.isNotBlank()) {
                sb.append("備註：").append(row.note).append('\n')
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
