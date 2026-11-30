package com.tuxunqr.android.data

import java.util.Locale

/**
 * On-device storage usage for the data settings page (v1.0.26),
 * pure JVM: every number the page shows is read for real on the
 * Android side (history file bytes, draft JSON bytes, share-cache
 * directory bytes); this object only formats and totals them, so
 * the formatting rules are unit-testable.
 */
object StorageLogic {

    /** A snapshot of what the app keeps on this device. */
    data class Usage(
        val historyCount: Int,
        val historyBytes: Long,
        val templateCount: Int,
        val draftBytes: Long,
        val shareCacheBytes: Long
    ) {
        /** Bytes total: history + draft + share cache. Templates
         *  live inside the settings store (same place as the
         *  draft), so they are reported as a count, not bytes, to
         *  avoid double counting. */
        val totalBytes: Long = totalBytes(historyBytes, draftBytes, shareCacheBytes)
    }

    /** Sum byte counts, clamping negatives (a failed read) to 0. */
    fun totalBytes(vararg parts: Long): Long =
        parts.sumOf { if (it < 0) 0L else it }

    /** Human-readable size: B below 1 KB, else KB / MB with one decimal. */
    fun formatBytes(bytes: Long): String {
        val safe = if (bytes < 0) 0L else bytes
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L ->
                String.format(Locale.ROOT, "%.1f KB", safe / 1024.0)
            else ->
                String.format(Locale.ROOT, "%.1f MB", safe / (1024.0 * 1024.0))
        }
    }
}
