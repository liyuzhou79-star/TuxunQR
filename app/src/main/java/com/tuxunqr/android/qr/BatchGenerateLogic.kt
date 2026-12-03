package com.tuxunqr.android.qr

import com.tuxunqr.android.data.LanguageLogic

/**
 * Batch generation planning: one line of input becomes one code.
 * Pure JVM so the split / validate / plan rules are unit-testable;
 * the create screen only renders the resulting plan.
 */
object BatchGenerateLogic {

    /** Hard cap per batch — more than this is two batches, not one. */
    const val MAX_LINES = 50

    /** Split multi-line input into payload lines: trimmed, blanks dropped. */
    fun splitLines(input: String): List<String> =
        input.lines().map { it.trim() }.filter { it.isNotEmpty() }

    /** One planned item: either a payload ready to encode, or the reason not. */
    sealed interface Planned {
        data class Ok(val line: String, val payload: String) : Planned
        data class Failed(val line: String, val reason: String) : Planned
    }

    /**
     * Plan a batch for [format] ("QR_CODE" or a BarcodeLogic format).
     * QR lines pass through as-is; barcode lines go through the same
     * validation as single generation, so a bad line fails in the
     * plan instead of halfway through rendering.
     */
    fun plan(
        lines: List<String>,
        format: String,
        language: String = LanguageLogic.TRADITIONAL
    ): List<Planned> =
        lines.map { line ->
            if (format == "QR_CODE") {
                Planned.Ok(line, line)
            } else {
                when (val v = BarcodeLogic.validate(format, line, language)) {
                    is BarcodeValidation.Ok -> Planned.Ok(line, v.value)
                    is BarcodeValidation.Error -> Planned.Failed(line, v.message)
                }
            }
        }

    /** Stable key for a batch, so re-tapping 生成 does not re-record history. */
    fun batchKey(lines: List<String>, format: String): String =
        (format + "|" + lines.joinToString("\n")).hashCode().toString()
}
