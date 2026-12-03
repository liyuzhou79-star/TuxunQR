package com.tuxunqr.android.qr

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

/**
 * GS1 check-digit verdict for product barcodes (v1.0.76): the
 * last digit of an EAN-13 / EAN-8 / UPC-A number is a check
 * digit computed from the others, there to catch misreads.
 *
 * Honest basis, verified against the bundled ZXing 3.5.3 jar:
 * UPCEANReader.decodeRow runs checkChecksum and throws
 * ChecksumException when it fails, and every decode path in
 * this app treats that as "nothing decoded" — so a scanned
 * product barcode has already passed this very check inside
 * the decoder. What this object adds is an independent
 * recomputation for display: the result page and the result
 * image card can say the digit was verified (已核對), and
 * content that arrived without decoding (an imported history
 * entry, say) still gets a truthful verdict instead of a free
 * pass. A mismatch never blocks any action; it only warns.
 *
 * One implementation: the arithmetic reuses [BarcodeLogic]'s
 * already-pinned EAN-13 / UPC-A check-digit functions (the
 * create side validates with the same algorithm) and adds the
 * EAN-8 variant. Pure JVM, unit-testable.
 */
object Gs1CheckDigit {

    sealed interface Verdict {
        data object Valid : Verdict
        data class Invalid(val expectedDigit: Int) : Verdict
    }

    /**
     * The verdict for one payload, or null when the check digit
     * does not apply: not an EAN-13 / EAN-8 / UPC-A format, not
     * all digits, or the length does not match the format.
     */
    fun verdict(format: String?, content: String): Verdict? {
        val digits = content.trim()
        if (digits.isEmpty() || !digits.all { it.isDigit() }) return null
        val expected = when (format) {
            "EAN_13" -> if (digits.length == 13) {
                BarcodeLogic.ean13CheckDigit(digits.substring(0, 12))
            } else {
                return null
            }
            "UPC_A" -> if (digits.length == 12) {
                BarcodeLogic.upcACheckDigit(digits.substring(0, 11))
            } else {
                return null
            }
            "EAN_8" -> if (digits.length == 8) {
                ean8CheckDigit(digits.substring(0, 7))
            } else {
                return null
            }
            else -> return null
        }
        val actual = digits[digits.length - 1] - '0'
        return if (actual == expected) {
            Verdict.Valid
        } else {
            Verdict.Invalid(expected)
        }
    }

    /** EAN-8 check digit for the first 7 digits. Weights 3,1,3,1,3,1,3 from the left. */
    fun ean8CheckDigit(first7: String): Int {
        var sum = 0
        for (i in first7.indices) {
            val d = first7[i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        return (10 - sum % 10) % 10
    }

    /**
     * Value text for the「校驗位」row on the result page and the
     * result image card (one wording for both), or null when the
     * check does not apply and no row is shown.
     */
    fun cardValue(
        format: String?,
        content: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? =
        when (val v = verdict(format, content)) {
            null -> null
            Verdict.Valid -> tr("已核對", language)
            is Verdict.Invalid ->
                tr("對不上，可能是誤讀（正確應為 %s）", language)
                    .format(v.expectedDigit)
        }

    /**
     * History-row warning suffix, or null. Only a mismatch is
     * worth row space — a valid digit is the normal case and the
     * row already carries the registration place — but the
     * wording comes from the same verdict as everywhere else.
     */
    fun historyWarning(
        format: String?,
        content: String,
        language: String = LanguageLogic.TRADITIONAL
    ): String? =
        if (verdict(format, content) is Verdict.Invalid) {
            tr("校驗位對不上", language)
        } else {
            null
        }
}
