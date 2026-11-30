package com.tuxunqr.android.qr

/**
 * Pure-JVM helpers for v1.0.1 features: 1D barcode input validation,
 * continuous-scan de-duplication and feedback throttling. No Android
 * types here, so everything is unit-testable.
 */

/** Result of validating/normalising user input for a 1D barcode. */
sealed interface BarcodeValidation {
    data class Ok(val value: String) : BarcodeValidation
    data class Error(val message: String) : BarcodeValidation
}

object BarcodeLogic {

    val SUPPORTED = listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39")

    fun label(format: String): String = when (format) {
        "CODE_128" -> "Code 128"
        "EAN_13" -> "EAN-13"
        "UPC_A" -> "UPC-A"
        "CODE_39" -> "Code 39"
        else -> format
    }

    /** Validate [input] for [format]; on success returns the value to encode. */
    fun validate(format: String, input: String): BarcodeValidation = when (format) {
        "EAN_13" -> validateEan13(input.trim())
        "UPC_A" -> validateUpcA(input.trim())
        "CODE_39" -> validateCode39(input)
        "CODE_128" -> validateCode128(input)
        else -> BarcodeValidation.Error("不認識這個條碼格式")
    }

    /** EAN-13 check digit for the first 12 digits. Weights 1,3,1,3... from the left. */
    fun ean13CheckDigit(first12: String): Int {
        var sum = 0
        for (i in first12.indices) {
            val d = first12[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        return (10 - sum % 10) % 10
    }

    private fun validateEan13(value: String): BarcodeValidation {
        if (value.isEmpty() || !value.all { it.isDigit() }) {
            return BarcodeValidation.Error("EAN-13 只能填數字")
        }
        return when (value.length) {
            12 -> BarcodeValidation.Ok(value + ean13CheckDigit(value))
            13 -> {
                val expected = ean13CheckDigit(value.substring(0, 12))
                if (value[12] - '0' == expected) {
                    BarcodeValidation.Ok(value)
                } else {
                    BarcodeValidation.Error("最後一位校驗位不對，按你填的前 12 位算，應該是 $expected")
                }
            }
            else -> BarcodeValidation.Error("EAN-13 要填 12 位數字（校驗位自動補）或完整的 13 位，你填了 ${value.length} 位")
        }
    }

    /** UPC-A check digit for the first 11 digits. Weights 3,1,3,1... from the left. */
    fun upcACheckDigit(first11: String): Int {
        var sum = 0
        for (i in first11.indices) {
            val d = first11[i] - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        return (10 - sum % 10) % 10
    }

    private fun validateUpcA(value: String): BarcodeValidation {
        if (value.isEmpty() || !value.all { it.isDigit() }) {
            return BarcodeValidation.Error("UPC-A 只能填數字")
        }
        return when (value.length) {
            11 -> BarcodeValidation.Ok(value + upcACheckDigit(value))
            12 -> {
                val expected = upcACheckDigit(value.substring(0, 11))
                if (value[11] - '0' == expected) {
                    BarcodeValidation.Ok(value)
                } else {
                    BarcodeValidation.Error("最後一位校驗位不對，按你填的前 11 位算，應該是 $expected")
                }
            }
            else -> BarcodeValidation.Error("UPC-A 要填 11 位數字（校驗位自動補）或完整的 12 位，你填了 ${value.length} 位")
        }
    }

    private val CODE39_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-. $/+%"

    private fun validateCode39(input: String): BarcodeValidation {
        val value = input.trim().uppercase()
        if (value.isEmpty()) return BarcodeValidation.Error("先填內容再生成")
        val bad = value.firstOrNull { it !in CODE39_CHARS }
        return if (bad != null) {
            BarcodeValidation.Error("Code 39 不支持「$bad」這個字符，只能用大寫字母、數字和 - . 空格 $ / + %")
        } else {
            BarcodeValidation.Ok(value)
        }
    }

    private fun validateCode128(input: String): BarcodeValidation {
        val value = input.trim()
        if (value.isEmpty()) return BarcodeValidation.Error("先填內容再生成")
        val bad = value.firstOrNull { it.code !in 32..126 }
        return if (bad != null) {
            BarcodeValidation.Error("Code 128 只能用常見英文字母、數字和符號，這個字符編不進去：$bad")
        } else {
            BarcodeValidation.Ok(value)
        }
    }
}

/**
 * Continuous-scan de-duplication: the same payload (text + format)
 * seen again within [windowMs] is ignored, so holding the camera on
 * one code does not fill the batch with copies.
 */
class BatchDeduper(private val windowMs: Long = 3_000L) {

    private val lastSeen = HashMap<String, Long>()

    /** Returns true when this scan should be recorded. */
    fun tryRecord(text: String, format: String?, nowMs: Long): Boolean {
        val key = "$format|$text"
        val last = lastSeen[key]
        if (last != null && nowMs - last < windowMs) return false
        lastSeen[key] = nowMs
        return true
    }

    fun reset() {
        lastSeen.clear()
    }
}

/** Simple time gate: at most one pass per [intervalMs]. */
class MinIntervalGate(private val intervalMs: Long) {

    private var lastPassMs: Long = Long.MIN_VALUE / 2

    fun tryPass(nowMs: Long): Boolean {
        if (nowMs - lastPassMs < intervalMs) return false
        lastPassMs = nowMs
        return true
    }
}
