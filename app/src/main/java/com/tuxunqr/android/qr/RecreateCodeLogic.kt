package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * "生成同款码" on the result page: decide whether a scanned payload
 * can be re-rendered as the same kind of code, and how. Pure logic;
 * the actual encoding lives in CodeRender and can still refuse
 * (a barcode whose digits fail its checksum, say), which the UI
 * reports instead of crashing.
 */
object RecreateCodeLogic {

    /** QR byte-mode ceiling we promise; longer text is refused up front. */
    const val MAX_QR_CHARS = 4000

    private val ONE_D_FORMATS = setOf(
        "CODE_128", "CODE_39", "CODE_93",
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "ITF", "CODABAR"
    )

    private val TWO_D_FORMATS = setOf("DATA_MATRIX", "AZTEC", "PDF_417")

    sealed interface Plan {
        /** Render [format]; [wide] picks the landscape card shape. */
        data class Render(val format: String, val wide: Boolean) : Plan

        /** Cannot be recreated; [reason] is user-facing wording. */
        data class Blocked(val reason: String) : Plan
    }

    fun plan(
        format: String?,
        raw: String,
        language: String = LanguageLogic.TRADITIONAL
    ): Plan {
        if (raw.isBlank()) {
            return Plan.Blocked(tr("內容是空的，沒法生成碼", language))
        }
        // History entries from before formats were recorded carry a
        // null format; those were QR codes.
        val fmt = format?.takeIf { it.isNotBlank() } ?: "QR_CODE"
        return when {
            fmt == "QR_CODE" ->
                if (raw.length > MAX_QR_CHARS) {
                    Plan.Blocked(tr("內容太長了，裝不進一張 QR 碼", language))
                } else {
                    Plan.Render("QR_CODE", wide = false)
                }
            fmt in TWO_D_FORMATS -> Plan.Render(fmt, wide = fmt == "PDF_417")
            fmt in ONE_D_FORMATS -> Plan.Render(fmt, wide = true)
            else -> Plan.Blocked(tr("這種碼暫時沒法原樣重新生成", language))
        }
    }
}
