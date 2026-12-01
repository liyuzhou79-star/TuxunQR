package com.tuxunqr.android.qr

/**
 * Create-page capacity estimate (v1.0.25), pure JVM.
 *
 * QR side: the payload is measured in UTF-8 bytes and compared
 * with the standard byte-mode capacity table (40 versions × the
 * four error-correction levels). The estimate reports the smallest
 * version that fits and how full that version would be — it is an
 * estimate ("約"), because an encoder may pack some content more
 * tightly, but byte mode is the safe upper bound the UI needs.
 *
 * Barcode side: a plain character count against a per-format
 * limit (fixed-length formats use their exact length; Code 39 /
 * Code 128 use their practical spec limits).
 */
object CapacityLogic {

    enum class Status { OK, NEAR, OVER }

    data class Estimate(
        val bytes: Int,
        /** Smallest fitting QR version (1–40); null when over. */
        val version: Int?,
        /** Bytes as a percentage of the fitting version's capacity. */
        val usagePercent: Int,
        val status: Status
    )

    /** Byte-mode capacities for versions 1..40, per EC level. */
    private val BYTE_CAPACITY: Map<String, IntArray> = mapOf(
        "L" to intArrayOf(
            17, 32, 53, 78, 106, 134, 154, 192, 230, 271,
            321, 367, 425, 458, 520, 586, 644, 718, 792, 858,
            929, 1003, 1091, 1171, 1273, 1367, 1465, 1528, 1628, 1732,
            1840, 1952, 2068, 2188, 2303, 2431, 2563, 2699, 2809, 2953
        ),
        "M" to intArrayOf(
            14, 26, 42, 62, 84, 106, 122, 152, 180, 213,
            251, 287, 331, 362, 412, 450, 504, 560, 624, 666,
            711, 779, 857, 911, 997, 1059, 1125, 1190, 1264, 1370,
            1455, 1541, 1631, 1725, 1812, 1914, 1992, 2102, 2216, 2331
        ),
        "Q" to intArrayOf(
            11, 20, 32, 46, 60, 74, 86, 108, 130, 151,
            177, 203, 241, 258, 292, 322, 364, 394, 442, 482,
            509, 565, 611, 661, 715, 751, 805, 868, 908, 982,
            1030, 1111, 1171, 1231, 1286, 1354, 1426, 1501, 1581, 1663
        ),
        "H" to intArrayOf(
            7, 14, 24, 34, 44, 58, 64, 84, 98, 119,
            137, 155, 177, 194, 220, 250, 280, 310, 338, 382,
            403, 439, 461, 511, 535, 593, 625, 658, 698, 742,
            790, 842, 898, 958, 983, 1051, 1093, 1139, 1219, 1273
        )
    )

    /** Versions at or above this count as "nearly the biggest code". */
    const val NEAR_VERSION = 35

    /**
     * The app encodes with a UTF-8 charset hint, so ZXing writes an
     * ECI header segment. Measured against the real encoder, that
     * costs exactly one byte of capacity at every version (e.g.
     * version 1/L holds 16 bytes, version 40/L holds 2952), so the
     * standard table is discounted by this much.
     */
    private const val ECI_OVERHEAD_BYTES = 1

    private fun effective(caps: IntArray, index: Int): Int =
        caps[index] - ECI_OVERHEAD_BYTES

    /** UTF-8 byte length, counted by hand (surrogate pairs = 4). */
    fun utf8Length(text: String): Int {
        var bytes = 0
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c.code < 0x80 -> bytes += 1
                c.code < 0x800 -> bytes += 2
                c.isHighSurrogate() && i + 1 < text.length &&
                    text[i + 1].isLowSurrogate() -> {
                    bytes += 4
                    i++
                }
                else -> bytes += 3
            }
            i++
        }
        return bytes
    }

    /** Largest payload (bytes) a QR at [ecLevel] can hold. */
    fun maxBytes(ecLevel: String): Int =
        effective(BYTE_CAPACITY[ecLevel] ?: BYTE_CAPACITY.getValue("M"), 39)

    /** Estimate how full a QR for [payload] at [ecLevel] would be. */
    fun estimate(payload: String, ecLevel: String): Estimate {
        val caps = BYTE_CAPACITY[ecLevel] ?: BYTE_CAPACITY.getValue("M")
        val bytes = utf8Length(payload)
        val index = caps.indices.firstOrNull { effective(caps, it) >= bytes } ?: -1
        return if (index < 0) {
            Estimate(
                bytes = bytes,
                version = null,
                usagePercent = if (maxBytes(ecLevel) > 0) {
                    bytes * 100 / maxBytes(ecLevel)
                } else {
                    100
                },
                status = Status.OVER
            )
        } else {
            Estimate(
                bytes = bytes,
                version = index + 1,
                usagePercent = bytes * 100 / effective(caps, index),
                status = if (index + 1 >= NEAR_VERSION) Status.NEAR else Status.OK
            )
        }
    }

    /** Character limit per barcode format; null for unknown formats. */
    fun barcodeLimit(format: String): Int? = when (format) {
        "EAN_13" -> 13
        "UPC_A" -> 12
        "CODE_39" -> 43
        "CODE_128" -> 80
        // The ITF writer itself refuses more than 80 digits.
        "ITF" -> 80
        // No hard limit in the format; an app-side practical guard
        // of the same size as Code 39's.
        "CODABAR" -> 40
        else -> null
    }

    /** Characters counted for the barcode limit (trimmed input). */
    fun barcodeCount(input: String): Int = input.trim().length

    /** True when the barcode input is longer than its format allows. */
    fun barcodeOverLimit(format: String, input: String): Boolean {
        val limit = barcodeLimit(format) ?: return false
        return barcodeCount(input) > limit
    }
}
