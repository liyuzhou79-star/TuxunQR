package com.tuxunqr.android.qr

/**
 * The result page's 「掃描資訊」 (scan info) lines (v1.0.85):
 * what the decoder itself reported about this decode, mapped
 * to plain display lines. Pure logic; the extraction from a
 * ZXing Result lives in [QrCodec.metadataOf].
 *
 * What is shown is bounded by what ZXing core 3.5.3 actually
 * puts into Result metadata (verified by encoding/decoding
 * experiments against the jar, not by guessing):
 * - ERROR_CORRECTION_LEVEL: QR gives "L"/"M"/"Q"/"H", Aztec a
 *   percentage string like "35%", PDF417 a level digit "0"–"8".
 * - ERRORS_CORRECTED / ERASURES_CORRECTED: counts, 0 on a clean
 *   decode — only shown when above zero, a zero is not news.
 * - UPC_EAN_EXTENSION: the +2/+5 supplement digits of a product
 *   barcode, present only when the code carries one.
 * Everything else ZXing reports (raw byte segments, AIM
 * symbology identifiers like "]Q2", a PDF417 metadata object,
 * POSSIBLE_COUNTRY) is either not plain-language or duplicates
 * the app's own GS1 registration-place line with worse wording,
 * and is deliberately not displayed.
 */
object ScanInfoLogic {

    /** Ordered (label, value) lines for the scan-info card. */
    fun displayLines(format: String?, metadata: Map<String, String>): List<Pair<String, String>> {
        if (metadata.isEmpty()) return emptyList()
        return buildList {
            ecLevelLine(format, metadata["ERROR_CORRECTION_LEVEL"])?.let { add(it) }
            metadata["UPC_EAN_EXTENSION"]?.takeIf { it.isNotBlank() }?.let {
                add("附加碼" to it)
            }
            repairedLine("修復了 %d 處錯誤", metadata["ERRORS_CORRECTED"])?.let { add(it) }
            repairedLine("修復了 %d 處擦除", metadata["ERASURES_CORRECTED"])?.let { add(it) }
        }
    }

    private fun ecLevelLine(format: String?, raw: String?): Pair<String, String>? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val shown = when (format) {
            "QR_CODE" -> when (value) {
                // The commonly quoted damage tolerance of each
                // QR error-correction level.
                "L" -> "L（約耐 7% 損傷）"
                "M" -> "M（約耐 15% 損傷）"
                "Q" -> "Q（約耐 25% 損傷）"
                "H" -> "H（約耐 30% 損傷）"
                else -> return null
            }
            "AZTEC" -> if (value.endsWith("%")) value else return null
            "PDF_417" -> {
                val level = value.toIntOrNull()
                if (level != null && level in 0..8) "第 $level 級" else return null
            }
            else -> return null
        }
        return "糾錯等級" to shown
    }

    private fun repairedLine(template: String, raw: String?): Pair<String, String>? {
        val count = raw?.trim()?.toIntOrNull() ?: return null
        if (count <= 0) return null
        return "解碼修復" to template.format(count)
    }
}
