package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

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
    fun displayLines(
        format: String?,
        metadata: Map<String, String>,
        language: String = LanguageLogic.TRADITIONAL
    ): List<Pair<String, String>> {
        if (metadata.isEmpty()) return emptyList()
        return buildList {
            ecLevelLine(format, metadata["ERROR_CORRECTION_LEVEL"], language)
                ?.let { add(it) }
            metadata["UPC_EAN_EXTENSION"]?.takeIf { it.isNotBlank() }?.let {
                add(tr("附加碼", language) to it)
            }
            repairedLine(
                tr("修復了 %d 處錯誤", language),
                metadata["ERRORS_CORRECTED"],
                language
            )?.let { add(it) }
            repairedLine(
                tr("修復了 %d 處擦除", language),
                metadata["ERASURES_CORRECTED"],
                language
            )?.let { add(it) }
        }
    }

    private fun ecLevelLine(
        format: String?,
        raw: String?,
        language: String
    ): Pair<String, String>? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val shown = when (format) {
            "QR_CODE" -> when (value) {
                // The commonly quoted damage tolerance of each
                // QR error-correction level.
                "L" -> tr("L（約耐 7% 損傷）", language)
                "M" -> tr("M（約耐 15% 損傷）", language)
                "Q" -> tr("Q（約耐 25% 損傷）", language)
                "H" -> tr("H（約耐 30% 損傷）", language)
                else -> return null
            }
            "AZTEC" -> if (value.endsWith("%")) value else return null
            "PDF_417" -> {
                val level = value.toIntOrNull()
                if (level != null && level in 0..8) {
                    tr("第 %s 級", language).format(level)
                } else {
                    return null
                }
            }
            else -> return null
        }
        return tr("糾錯等級", language) to shown
    }

    private fun repairedLine(
        template: String,
        raw: String?,
        language: String = LanguageLogic.TRADITIONAL
    ): Pair<String, String>? {
        val count = raw?.trim()?.toIntOrNull() ?: return null
        if (count <= 0) return null
        return tr("解碼修復", language) to template.format(count)
    }
}
