package com.tuxunqr.android.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** File-name generation for saved code images. Pure and testable. */
object FileNames {

    /**
     * Timestamped PNG name so saving twice never overwrites:
     * tuxunqr-20251130-205501.png
     */
    fun codeImageFileName(nowMs: Long, index: Int = 0): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        // Batch saves within the same second get -2, -3, ... so no
        // file silently overwrites the previous one.
        return if (index <= 0) "tuxunqr-$stamp.png" else "tuxunqr-$stamp-${index + 1}.png"
    }

    /** History backup name: tuxunqr-backup-20251130-205501.json */
    fun backupFileName(nowMs: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return "tuxunqr-backup-$stamp.json"
    }
}
