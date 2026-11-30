package com.tuxunqr.android.data

import com.tuxunqr.android.qr.FormatNames
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * History export formatting (CSV / TXT). Pure functions of the entry
 * list so the exact output is unit-testable; the UI only writes the
 * resulting text to the document the user picked.
 */
object HistoryExport {

    private fun timeText(timestamp: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestamp))

    private fun kindLabel(entry: HistoryEntry): String =
        if (entry.kind == HistoryEntry.KIND_CREATE) "製作" else "掃描"

    private fun csvCell(value: String): String =
        "\"" + value.replace("\"", "\"\"") + "\""

    /** CSV with a header row; every cell quoted, so any content is safe. */
    fun formatCsv(entries: List<HistoryEntry>): String {
        val sb = StringBuilder()
        sb.append("類型,格式,內容,時間,收藏\n")
        for (entry in entries) {
            sb.append(csvCell(kindLabel(entry))).append(',')
                .append(csvCell(FormatNames.displayName(entry.format))).append(',')
                .append(csvCell(entry.content)).append(',')
                .append(csvCell(timeText(entry.timestamp))).append(',')
                .append(csvCell(if (entry.favorite) "是" else "否"))
                .append('\n')
        }
        return sb.toString()
    }

    /** Human-readable TXT: one block per entry. */
    fun formatTxt(entries: List<HistoryEntry>): String {
        val sb = StringBuilder()
        sb.append("TuxunQR 歷史記錄（共 ${entries.size} 條）\n")
        for (entry in entries) {
            sb.append("\n———\n")
            sb.append("類型：").append(kindLabel(entry))
                .append(" · ").append(FormatNames.displayName(entry.format))
                .append(" · ").append(timeText(entry.timestamp))
            if (entry.favorite) sb.append(" · 已收藏")
            sb.append('\n')
            sb.append(entry.content).append('\n')
        }
        return sb.toString()
    }

    /** Suggested export file name, e.g. tuxunqr-history-20251130-204501.csv */
    fun exportFileName(nowMs: Long, extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return "tuxunqr-history-$stamp.$extension"
    }
}
