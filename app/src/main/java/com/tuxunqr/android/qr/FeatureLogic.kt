package com.tuxunqr.android.qr

import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.tr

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

    val SUPPORTED = listOf("CODE_128", "EAN_13", "UPC_A", "CODE_39", "ITF", "CODABAR")

    fun label(format: String): String = when (format) {
        "CODE_128" -> "Code 128"
        "EAN_13" -> "EAN-13"
        "UPC_A" -> "UPC-A"
        "CODE_39" -> "Code 39"
        "ITF" -> "ITF"
        "CODABAR" -> "Codabar"
        "NOISE" -> "噪點碼"
        else -> format
    }

    /**
     * Validate [input] for [format]; on success returns the value to encode.
     *
     * Deliberately wider than [SUPPORTED] (v1.0.197): the create
     * form's dropdown only offers six formats, but a scanned
     * code refilled from history ("再做一個",
     * RecreateLogic.draftFromPayload) can arrive in any of the
     * fourteen generatable formats, and the refill must not die
     * in validation for the other eight. validate answers "can
     * this be encoded"; SUPPORTED answers "what the form offers".
     * (v1.0.216: the fourteenth is the noise code — its refill
     * used to die here with "不認識這個條碼格式".)
     */
    fun validate(
        format: String,
        input: String,
        language: String = LanguageLogic.TRADITIONAL
    ): BarcodeValidation = when (format) {
        "EAN_13" -> validateEan13(input.trim(), language)
        "EAN_8" -> validateEan8(input.trim(), language)
        "UPC_A" -> validateUpcA(input.trim(), language)
        "UPC_E" -> validateUpcE(input.trim(), language)
        "CODE_39" -> validateCode39(input, language)
        "CODE_93" -> validateCode93(input, language)
        "CODE_128" -> validateCode128(input, language)
        "ITF" -> validateItf(input.trim(), language)
        "CODABAR" -> validateCodabar(input, language)
        "DATA_MATRIX", "AZTEC", "PDF_417" -> validateTwoDimensional(input, language)
        "NOISE" -> validateNoise(input, language)
        else -> BarcodeValidation.Error(tr("不認識這個條碼格式", language))
    }

    /**
     * Noise code (v1.0.216): the payload is the envelope text
     * (encrypted form) or the plain text itself, and
     * [NoiseCode.payloadBytesFor] is the one place that turns
     * either into bytes — so validation asks it. Empty refuses
     * like every other format; a payload that fits no grid
     * refuses with the same wording generation itself uses
     * when the render comes back null, so the field and the
     * button can never disagree.
     */
    private fun validateNoise(input: String, language: String): BarcodeValidation {
        val value = input.trim()
        if (value.isEmpty()) {
            return BarcodeValidation.Error(tr("先填內容再生成", language))
        }
        val (bytes, _) = NoiseCode.payloadBytesFor(value)
            ?: return BarcodeValidation.Error(
                tr("內容太長或格式不支持，這張碼生成不了", language)
            )
        if (!NoiseCode.fits(bytes.size)) {
            return BarcodeValidation.Error(
                tr("內容太長或格式不支持，這張碼生成不了", language)
            )
        }
        return BarcodeValidation.Ok(value)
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

    private fun validateEan13(value: String, language: String): BarcodeValidation {
        if (value.isEmpty() || !value.all { it.isDigit() }) {
            return BarcodeValidation.Error(tr("EAN-13 只能填數字", language))
        }
        return when (value.length) {
            12 -> BarcodeValidation.Ok(value + ean13CheckDigit(value))
            13 -> {
                val expected = ean13CheckDigit(value.substring(0, 12))
                if (value[12] - '0' == expected) {
                    BarcodeValidation.Ok(value)
                } else {
                    BarcodeValidation.Error(
                    tr("最後一位校驗位不對，按你填的前 12 位算，應該是 %s", language)
                        .format(expected)
                )
                }
            }
            else -> BarcodeValidation.Error(
                tr("EAN-13 要填 12 位數字（校驗位自動補）或完整的 13 位，你填了 %s 位", language)
                    .format(value.length)
            )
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

    private fun validateUpcA(value: String, language: String): BarcodeValidation {
        if (value.isEmpty() || !value.all { it.isDigit() }) {
            return BarcodeValidation.Error(tr("UPC-A 只能填數字", language))
        }
        return when (value.length) {
            11 -> BarcodeValidation.Ok(value + upcACheckDigit(value))
            12 -> {
                val expected = upcACheckDigit(value.substring(0, 11))
                if (value[11] - '0' == expected) {
                    BarcodeValidation.Ok(value)
                } else {
                    BarcodeValidation.Error(
                    tr("最後一位校驗位不對，按你填的前 11 位算，應該是 %s", language)
                        .format(expected)
                )
                }
            }
            else -> BarcodeValidation.Error(
                tr("UPC-A 要填 11 位數字（校驗位自動補）或完整的 12 位，你填了 %s 位", language)
                    .format(value.length)
            )
        }
    }

    /** EAN-8: 7 digits (check digit appended) or a full 8 with a valid check digit. */
    private fun validateEan8(value: String, language: String): BarcodeValidation {
        if (value.isEmpty() || !value.all { it.isDigit() }) {
            return BarcodeValidation.Error(tr("EAN-8 只能填數字", language))
        }
        return when (value.length) {
            7 -> BarcodeValidation.Ok(
                value + Gs1CheckDigit.ean8CheckDigit(value)
            )
            8 -> {
                val expected = Gs1CheckDigit.ean8CheckDigit(value.substring(0, 7))
                if (value[7] - '0' == expected) {
                    BarcodeValidation.Ok(value)
                } else {
                    BarcodeValidation.Error(
                    tr("最後一位校驗位不對，按你填的前 7 位算，應該是 %s", language)
                        .format(expected)
                )
                }
            }
            else -> BarcodeValidation.Error(
                tr("EAN-8 要填 7 位數字（校驗位自動補）或完整的 8 位，你填了 %s 位", language)
                    .format(value.length)
            )
        }
    }

    /**
     * UPC-E check digit for the first 7 digits (number system +
     * 6 data digits): expand to the 11-digit UPC-A form, then
     * the UPC-A check digit. Expansion by the last data digit:
     * 0–2 → NS d1 d2 d6 0000 d3 d4 d5; 3 → NS d1 d2 d3 00000 d4 d5;
     * 4 → NS d1 d2 d3 d4 00000 d5; 5–9 → NS d1 d2 d3 d4 d5 0000 d6.
     * Verified against the writer: "0421000" → 7, "1234567" → 0.
     */
    fun upcECheckDigit(first7: String): Int {
        val d = first7.map { it - '0' }
        val expanded = when (d[6]) {
            0, 1, 2 -> "${d[0]}${d[1]}${d[2]}${d[6]}0000${d[3]}${d[4]}${d[5]}"
            3 -> "${d[0]}${d[1]}${d[2]}${d[3]}00000${d[4]}${d[5]}"
            4 -> "${d[0]}${d[1]}${d[2]}${d[3]}${d[4]}00000${d[5]}"
            else -> "${d[0]}${d[1]}${d[2]}${d[3]}${d[4]}${d[5]}0000${d[6]}"
        }
        return upcACheckDigit(expanded)
    }

    /** UPC-E: 7 digits (check digit appended) or a full 8 with a valid check digit. */
    private fun validateUpcE(value: String, language: String): BarcodeValidation {
        if (value.isEmpty() || !value.all { it.isDigit() }) {
            return BarcodeValidation.Error(tr("UPC-E 只能填數字", language))
        }
        return when (value.length) {
            7 -> BarcodeValidation.Ok(value + upcECheckDigit(value))
            8 -> {
                val expected = upcECheckDigit(value.substring(0, 7))
                if (value[7] - '0' == expected) {
                    BarcodeValidation.Ok(value)
                } else {
                    BarcodeValidation.Error(
                    tr("最後一位校驗位不對，按你填的前 7 位算，應該是 %s", language)
                        .format(expected)
                )
                }
            }
            else -> BarcodeValidation.Error(
                tr("UPC-E 要填 7 位數字（校驗位自動補）或完整的 8 位，你填了 %s 位", language)
                    .format(value.length)
            )
        }
    }

    /**
     * Code 93: the writer handles the full printable ASCII range
     * (shift characters included — "abc-123" round-trips lowercase),
     * so unlike Code 39 nothing is uppercased here; the value is
     * taken as-is and the encode check in the form still guards
     * anything the writer refuses.
     */
    private fun validateCode93(input: String, language: String): BarcodeValidation {
        val value = input.trim()
        if (value.isEmpty()) return BarcodeValidation.Error(tr("先填內容再生成", language))
        val bad = value.firstOrNull { it.code !in 32..126 }
        return if (bad != null) {
            BarcodeValidation.Error(tr("Code 93 只能用常見英文字母、數字和符號，這個字符編不進去：%s", language).format(bad))
        } else {
            BarcodeValidation.Ok(value)
        }
    }

    /**
     * Data Matrix / Aztec / PDF417: the writers take arbitrary
     * text, so validation is only "not blank" — length and
     * encodability are still guarded by the encode check in the
     * form (generate() refuses what the writer refuses).
     */
    private fun validateTwoDimensional(input: String, language: String): BarcodeValidation {
        val value = input.trim()
        if (value.isEmpty()) return BarcodeValidation.Error(tr("先填內容再生成", language))
        return BarcodeValidation.Ok(value)
    }

    private val CODE39_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-. $/+%"

    private fun validateCode39(input: String, language: String): BarcodeValidation {
        val value = input.trim().uppercase()
        if (value.isEmpty()) return BarcodeValidation.Error(tr("先填內容再生成", language))
        val bad = value.firstOrNull { it !in CODE39_CHARS }
        return if (bad != null) {
            BarcodeValidation.Error(tr("Code 39 不支持「%s」這個字符，只能用大寫字母、數字和 - . 空格 $ / + %%", language).format(bad))
        } else {
            BarcodeValidation.Ok(value)
        }
    }

    private fun validateCode128(input: String, language: String): BarcodeValidation {
        val value = input.trim()
        if (value.isEmpty()) return BarcodeValidation.Error(tr("先填內容再生成", language))
        val bad = value.firstOrNull { it.code !in 32..126 }
        return if (bad != null) {
            BarcodeValidation.Error(tr("Code 128 只能用常見英文字母、數字和符號，這個字符編不進去：%s", language).format(bad))
        } else {
            BarcodeValidation.Ok(value)
        }
    }

    /**
     * ITF (Interleaved 2 of 5): digits only, encoded in pairs, so
     * the length must be even. The ZXing writer hard-fails on odd
     * lengths and on more than 80 digits; both are refused here
     * with plain wording instead of a failed generation.
     */
    private fun validateItf(value: String, language: String): BarcodeValidation {
        if (value.isEmpty()) return BarcodeValidation.Error(tr("先填內容再生成", language))
        if (!value.all { it.isDigit() }) {
            return BarcodeValidation.Error(tr("ITF 只能填數字", language))
        }
        if (value.length > 80) {
            return BarcodeValidation.Error(tr("ITF 最多 80 位數字，你填了 %s 位", language).format(value.length))
        }
        if (value.length % 2 != 0) {
            return BarcodeValidation.Error(tr("ITF 要填偶數位數字（兩位一組編碼），你填了 %s 位", language).format(value.length))
        }
        return BarcodeValidation.Ok(value)
    }

    private val CODABAR_GUARDS = "ABCD"
    private val CODABAR_DATA_CHARS = "0123456789-$:/.+"

    /**
     * Codabar: a run of data characters (digits and -$:/.+) fenced
     * by start/stop guard letters A–D. Mirrors the ZXing writer's
     * own rules (verified against its bytecode): guards on both
     * ends are kept as-is, no guards at all gets an automatic "A"
     * on both ends, and a guard on only one end is an error there —
     * here it is a plain-language refusal instead. Guards inside
     * the data are not data characters and are refused by name.
     * Note the reader strips the guards back off when scanning,
     * so a created "A12345A" scans back as "12345".
     */
    private fun validateCodabar(input: String, language: String): BarcodeValidation {
        val value = input.trim().uppercase()
        if (value.isEmpty()) return BarcodeValidation.Error(tr("先填內容再生成", language))
        val startsWithGuard = value.first() in CODABAR_GUARDS
        val endsWithGuard = value.length >= 2 && value.last() in CODABAR_GUARDS
        if (startsWithGuard != endsWithGuard) {
            return BarcodeValidation.Error(
                tr("起止符要兩頭都有：開頭和結尾各放一個 A、B、C、D，或者兩頭都不放，App 會自動補 A", language)
            )
        }
        val data = if (startsWithGuard) value.substring(1, value.length - 1) else value
        if (data.isEmpty()) {
            return BarcodeValidation.Error(tr("起止符中間要填上數字內容，例如 A12345A", language))
        }
        val bad = data.firstOrNull { it !in CODABAR_DATA_CHARS }
        if (bad != null) {
            return BarcodeValidation.Error(
                tr("Codabar 不支持「%s」這個字符，只能用數字和 - $ : / . +，A 到 D 只能放在開頭和結尾當起止符", language)
                    .format(bad)
            )
        }
        return BarcodeValidation.Ok(if (startsWithGuard) value else "A${value}A")
    }
}

/**
 * Continuous-scan de-duplication: the same payload (text + format)
 * seen again within [windowMs] is ignored, so holding the camera on
 * one code does not fill the batch with copies.
 */
class BatchDeduper(private val windowMs: Long = 3_000L) {

    private val lastSeen = HashMap<String, Long>()

    /** Keys currently tracked (tests/diagnostics). */
    val trackedCount: Int
        get() = lastSeen.size

    /** Returns true when this scan should be recorded. */
    fun tryRecord(text: String, format: String?, nowMs: Long): Boolean {
        val key = "$format|$text"
        val last = lastSeen[key]
        if (last != null && nowMs - last < windowMs) return false
        lastSeen[key] = nowMs
        pruneExpired(nowMs)
        return true
    }

    /**
     * Drop entries whose window has fully passed (v1.0.153,
     * long-scan stability drill). Such an entry is
     * indistinguishable from an absent one — the next sighting
     * records either way — so pruning changes no verdict; it
     * only keeps the map bounded by the distinct codes seen
     * inside one window instead of growing for the whole
     * batch lifetime. Runs only once the map is past
     * [PRUNE_WHEN_OVER], so ordinary batches never pay for it.
     */
    private fun pruneExpired(nowMs: Long) {
        if (lastSeen.size <= PRUNE_WHEN_OVER) return
        val it = lastSeen.entries.iterator()
        while (it.hasNext()) {
            if (nowMs - it.next().value >= windowMs) it.remove()
        }
    }

    fun reset() {
        lastSeen.clear()
    }

    companion object {
        const val PRUNE_WHEN_OVER = 64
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

/**
 * Human-readable names for ZXing format ids. One implementation used
 * by the result page, the history list, the batch bar and exports, so
 * a Data Matrix never shows up labelled as a QR code anywhere.
 */
object FormatNames {

    fun displayName(format: String?): String = when (format) {
        null, "" -> "QR 碼"
        "QR_CODE" -> "QR 碼"
        "MICRO_QR_CODE" -> "Micro QR 碼"
        "RMQR_CODE" -> "rMQR 碼"
        "MAXICODE" -> "MaxiCode"
        "DATA_MATRIX" -> "Data Matrix"
        "PDF_417" -> "PDF417"
        "AZTEC" -> "Aztec"
        "EAN_13" -> "EAN-13"
        "EAN_8" -> "EAN-8"
        "UPC_A" -> "UPC-A"
        "UPC_E" -> "UPC-E"
        "CODE_128" -> "Code 128"
        "CODE_39" -> "Code 39"
        "CODE_93" -> "Code 93"
        "ITF" -> "ITF"
        "CODABAR" -> "Codabar"
        "DATA_BAR" -> "GS1 DataBar"
        "DATA_BAR_EXPANDED" -> "GS1 DataBar 擴展"
        "DATA_BAR_LIMITED" -> "GS1 DataBar 有限"
        // The in-house noise code (v1.0.108) is a scannable
        // format too; without this row its entries showed the
        // raw string "NOISE" on the result badge, history rows
        // and exports (found by the v1.0.161 action audit).
        "NOISE" -> "噪點碼"
        else -> format
    }

    /**
     * The display name in [language] (v1.0.203): the Traditional
     * name is the table key, so an unknown format passes through
     * unchanged in every language.
     */
    fun displayName(format: String?, language: String): String =
        com.tuxunqr.android.data.tr(displayName(format), language)
}

/** Mean luminance (0–255) of a Y plane, sampling every [step]-th byte. */
fun averageLuminance(yPlane: ByteArray, step: Int = 16): Int {
    if (yPlane.isEmpty()) return 0
    val stride = if (step < 1) 1 else step
    var sum = 0L
    var count = 0L
    var i = 0
    while (i < yPlane.size) {
        sum += yPlane[i].toInt() and 0xFF
        count++
        i += stride
    }
    return if (count == 0L) 0 else (sum / count).toInt()
}

/**
 * Decides when the scene counts as "too dark" for scanning. Needs
 * [neededStreak] consecutive dark samples before switching on, and a
 * single clearly-bright sample switches it back off — the gap between
 * the two thresholds (hysteresis) keeps the hint from flickering.
 */
class LowLightTracker(
    private val darkThreshold: Int = 55,
    private val brightThreshold: Int = 80,
    private val neededStreak: Int = 3
) {
    private var darkStreak = 0

    var isLowLight: Boolean = false
        private set

    /** Feed one average-luminance sample; returns the current verdict. */
    fun record(avgLuminance: Int): Boolean {
        when {
            avgLuminance >= brightThreshold -> {
                darkStreak = 0
                isLowLight = false
            }
            avgLuminance < darkThreshold -> {
                darkStreak++
                if (darkStreak >= neededStreak) isLowLight = true
            }
            else -> darkStreak = 0
        }
        return isLowLight
    }

    fun reset() {
        darkStreak = 0
        isLowLight = false
    }
}

/**
 * Which decode attempts one camera frame gets. Most 2D symbologies
 * (QR, Data Matrix, Aztec, PDF417) decode at any rotation, so running
 * three rotated retries on every frame was the main waste: ordinary
 * frames only try the plain orientation (plus the inverted pass when
 * enabled), and every [fullPlanEvery]-th frame runs the full plan
 * with rotations for sideways 1D barcodes.
 */
object DecodePlan {

    enum class Attempt { NORMAL, ROTATED, CENTER_CROP, MIRRORED, INVERTED }

    const val FULL_PLAN_EVERY = 4L

    /**
     * The mirrored pass (v1.0.88) runs on one frame in sixteen:
     * most formats read mirrored images natively, so this only
     * rescues Data Matrix / PDF417 (and mirrored+inverted
     * stacks) — worth one byte-flip plus a decode on 1/16 of
     * frames, not worth touching the other fifteen.
     */
    const val MIRRORED_EVERY = 16L

    /**
     * Low-light scheduling threshold for the enhancement looks
     * inside the NORMAL attempt (v1.0.152, batch-50 low-light
     * drill): on a frame whose mean luminance is below this,
     * the looks run on EVERY frame instead of only on
     * full-plan frames. Measured basis (local JVM, Java chain,
     * synthetic 1280x720 frames, multiplicative dim + fresh
     * per-frame sensor noise): at mean 56-61 the plain look
     * already misses EAN-13 / Code 128 / Data Matrix outright
     * and their hits land only on full-plan frames (1D codes
     * confirm at frame 8 instead of 2); at mean 36-39 all
     * four test formats behave that way; at mean 80+ the
     * plain look hits every frame again. The looks themselves
     * read every dark frame when scheduled (14/14 in the
     * every-frame control run) — the gap was pure scheduling.
     * This threshold is deliberately higher than the
     * LowLightTracker's 55: that one decides whether to hint
     * or light the torch (a user-visible decision), this one
     * only spends decoder time the user cannot see.
     */
    const val DARK_LOOKS_MAX_MEAN_LUMINANCE = 70

    fun attemptsFor(frameIndex: Long, tryInverted: Boolean): List<Attempt> {
        val full = frameIndex % FULL_PLAN_EVERY == 0L
        return buildList {
            add(Attempt.NORMAL)
            if (full) add(Attempt.ROTATED)
            // Distant small codes: on full-plan frames only, the
            // frame centre gets one more pass on its own before
            // the inverted attempt (v1.0.31).
            if (full) add(Attempt.CENTER_CROP)
            if (frameIndex % MIRRORED_EVERY == 0L) add(Attempt.MIRRORED)
            if (tryInverted) add(Attempt.INVERTED)
        }
    }
}

/**
 * Power-save scan throttle (v1.0.38): when nothing has decoded
 * for a while, decode attempts space out in steps instead of
 * running on every camera frame; one successful decode restores
 * full speed immediately. Time-based (the caller feeds wall-clock
 * milliseconds), so the whole state machine is unit-testable
 * with a fake clock.
 *
 * It sits in front of [DecodePlan], never inside it: the
 * throttle decides WHICH frames get decoded at all, DecodePlan
 * decides what a decoded frame tries. The frame index only
 * advances on frames that pass the throttle, so the full-plan
 * cadence counts real decode attempts.
 */
class PowerSaveThrottle {

    private var idleSinceMs: Long = -1L
    private var lastAttemptMs: Long = -1L

    /** Minimum spacing between decode attempts at [nowMs]. */
    fun intervalMs(nowMs: Long): Long {
        if (idleSinceMs < 0L) return 0L
        val idle = nowMs - idleSinceMs
        return when {
            idle < TIER1_AFTER_MS -> 0L
            idle < TIER2_AFTER_MS -> TIER1_INTERVAL_MS
            idle < TIER3_AFTER_MS -> TIER2_INTERVAL_MS
            else -> TIER3_INTERVAL_MS
        }
    }

    /** Ask about one frame; a yes also records the attempt. */
    fun shouldDecode(nowMs: Long): Boolean {
        if (idleSinceMs < 0L) {
            idleSinceMs = nowMs
            lastAttemptMs = nowMs
            return true
        }
        val interval = intervalMs(nowMs)
        if (interval <= 0L || nowMs - lastAttemptMs >= interval) {
            lastAttemptMs = nowMs
            return true
        }
        return false
    }

    /** A code just decoded: idle time restarts from zero. */
    fun onDecoded(nowMs: Long) {
        idleSinceMs = nowMs
        lastAttemptMs = nowMs
    }

    /** Camera rebound / switched: start from a clean slate. */
    fun reset() {
        idleSinceMs = -1L
        lastAttemptMs = -1L
    }

    companion object {
        const val TIER1_AFTER_MS = 10_000L
        const val TIER2_AFTER_MS = 30_000L
        const val TIER3_AFTER_MS = 60_000L
        const val TIER1_INTERVAL_MS = 150L
        const val TIER2_INTERVAL_MS = 400L
        const val TIER3_INTERVAL_MS = 1_000L
    }
}
