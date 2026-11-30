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
    fun codeImageFileName(nowMs: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return "tuxunqr-$stamp.png"
    }
}
