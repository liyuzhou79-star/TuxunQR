package com.tuxunqr.android.qr

import android.graphics.Bitmap
import zxingcpp.BarcodeReader

/**
 * The zxing-cpp native reader (v1.0.111), Android wrapper
 * 3.0.2 (built in-house since v1.0.173, docs/ZXING_BUILD.md)
 * — the primary decode engine from this version on. Faults
 * are contained by [CppEngineGuard] (v1.0.174): a load or
 * construction failure latches the engine off for the session,
 * but a single failed read only voids that read — the caller
 * falls back to the Java ZXing chain for that frame, other
 * codes in the frame included — and a single unconvertible
 * result is dropped on its own. A cpp hit is an ordinary
 * [DecodedCode]: it goes through the same confirmation
 * tracker, habits and result flow as a Java hit.
 *
 * Options mirror the Java chain's intent: the app's formats
 * (19 since v1.0.173 — the Java chain's 14 plus the five the
 * Java library has no reader for: MICRO_QR_CODE, RMQR_CODE
 * and the GS1 DataBar trio), harder search, rotation and
 * inversion tried inside the engine (it is much faster at
 * all three than the Java attempt plan), and PLAIN text mode
 * so content arrives raw — the HRI mode would rewrite GS1
 * payloads with parentheses and break the app's own GS1
 * handling.
 *
 * The wrapper itself is built in-house from the pinned
 * 3.0.2 sources since v1.0.173 (docs/ZXING_BUILD.md): the
 * published AAR's JNI format-name table cannot carry the
 * variant formats the DataBar readers return (DataBarOmni /
 * DataBarStk / DataBarStkOmni / DataBarExpStk) — a hit would
 * throw inside the native read — so the in-repo patch maps
 * those four variants onto their family names and the GS1
 * DataBar family is requested like everything else. DX Film
 * Edge stays out (a misread on the official samples, and no
 * place in this app's scenes).
 */
object ZxingCppEngine {

    private val FORMATS = setOf(
        BarcodeReader.Format.QR_CODE,
        BarcodeReader.Format.MICRO_QR_CODE,
        BarcodeReader.Format.RMQR_CODE,
        BarcodeReader.Format.DATA_MATRIX,
        BarcodeReader.Format.AZTEC,
        BarcodeReader.Format.PDF_417,
        BarcodeReader.Format.MAXICODE,
        BarcodeReader.Format.EAN_13,
        BarcodeReader.Format.EAN_8,
        BarcodeReader.Format.UPC_A,
        BarcodeReader.Format.UPC_E,
        BarcodeReader.Format.CODE_128,
        BarcodeReader.Format.CODE_39,
        BarcodeReader.Format.CODE_93,
        BarcodeReader.Format.ITF,
        BarcodeReader.Format.CODABAR,
        BarcodeReader.Format.DATA_BAR,
        BarcodeReader.Format.DATA_BAR_EXPANDED,
        BarcodeReader.Format.DATA_BAR_LIMITED
    )

    /**
     * The formats this engine is configured to request, in
     * the app's own vocabulary (v1.0.115 audit view): derived
     * from [FORMATS] through the same mapping decode results
     * pass through, so a format added to the request set
     * shows up here under its app name — or, for a format
     * with no explicit mapping, under its raw enum name,
     * which the era drill test rejects. Exactly the app's 16.
     */
    val requestedFormatNames: Set<String>
        get() = FORMATS.map { formatName(it) }.toSet()

    @Volatile
    private var singleReader: BarcodeReader? = null

    @Volatile
    private var multiReader: BarcodeReader? = null

    /** The fault policy (v1.0.174): decides which failures
     *  latch the engine and keeps the session's fault counts.
     *  Exposed for diagnostics and the audit trail. */
    val guard = CppEngineGuard()

    /** True while the engine is not latched off. For
     *  diagnostics and the audit trail, not for control flow. */
    val available: Boolean
        get() = !guard.latched

    private fun makeReader(maxSymbols: Int): BarcodeReader? {
        if (guard.latched) return null
        return try {
            BarcodeReader(
                BarcodeReader.Options(
                    formats = FORMATS,
                    tryHarder = true,
                    tryRotate = true,
                    tryInvert = true,
                    tryDownscale = true,
                    maxNumberOfSymbols = maxSymbols,
                    textMode = BarcodeReader.TextMode.PLAIN
                )
            )
        } catch (t: Throwable) {
            guard.onConstructionFailure()
            null
        }
    }

    private fun reader(multi: Boolean): BarcodeReader? {
        if (guard.latched) return null
        return if (multi) {
            multiReader ?: makeReader(0xff)?.also { multiReader = it }
        } else {
            singleReader ?: makeReader(1)?.also { singleReader = it }
        }
    }

    /** Wrapper format names in the app's own vocabulary. The
     *  3.0.2 wrapper reports symbologies at family level (an
     *  ISBN book comes back as EAN_13 natively, PDF417 variants
     *  as PDF_417), so the mapping is short. Micro QR and rMQR
     *  keep their own names since v1.0.170 — they are distinct
     *  symbologies with their own display names, not QR codes
     *  that happen to be small. The DataBar variants arrive
     *  already folded onto these three family names by the
     *  in-house JNI patch (v1.0.173), so no variant name can
     *  ever surface here. */
    private fun formatName(format: BarcodeReader.Format): String =
        when (format) {
            BarcodeReader.Format.QR_CODE -> "QR_CODE"
            BarcodeReader.Format.MICRO_QR_CODE -> "MICRO_QR_CODE"
            BarcodeReader.Format.RMQR_CODE -> "RMQR_CODE"
            BarcodeReader.Format.MAXICODE -> "MAXICODE"
            BarcodeReader.Format.DATA_MATRIX -> "DATA_MATRIX"
            BarcodeReader.Format.AZTEC -> "AZTEC"
            BarcodeReader.Format.PDF_417 -> "PDF_417"
            BarcodeReader.Format.EAN_13 -> "EAN_13"
            BarcodeReader.Format.EAN_8 -> "EAN_8"
            BarcodeReader.Format.UPC_A -> "UPC_A"
            BarcodeReader.Format.UPC_E -> "UPC_E"
            BarcodeReader.Format.CODE_128 -> "CODE_128"
            BarcodeReader.Format.CODE_39 -> "CODE_39"
            BarcodeReader.Format.CODE_93 -> "CODE_93"
            BarcodeReader.Format.ITF -> "ITF"
            BarcodeReader.Format.CODABAR -> "CODABAR"
            BarcodeReader.Format.DATA_BAR -> "DATA_BAR"
            BarcodeReader.Format.DATA_BAR_EXPANDED ->
                "DATA_BAR_EXPANDED"
            BarcodeReader.Format.DATA_BAR_LIMITED ->
                "DATA_BAR_LIMITED"
            else -> format.name
        }

    private fun convert(
        result: BarcodeReader.Result
    ): DecodedCode? {
        // Per-result isolation (v1.0.174): a hit whose format
        // name lands outside the app's known set — the mapping
        // fallthrough below returning a raw enum name — is
        // dropped on its own and counted, never allowed to
        // poison the rest of the frame's results. With the
        // in-house name table this cannot fire for any
        // requested format; it is the containment for a
        // hypothetical future unmapped return.
        if (formatName(result.format) !in requestedFormatNames) {
            guard.onResultDropped()
            return null
        }
        val text = result.text ?: return null
        // MaxiCode guard (v1.0.170): the official
        // mode4-mixed-ecis sample (an ECI test pattern with no
        // plain-text expectation) comes back from the core as
        // a MaxiCode hit with EMPTY text. An empty result page
        // helps nobody, so that one shape is dropped here —
        // MaxiCode only; every other format's empty payload,
        // if one ever occurs, keeps the historical behaviour.
        if (text.isEmpty() &&
            result.format == BarcodeReader.Format.MAXICODE
        ) {
            return null
        }
        val pos = result.position
        val points = listOf(
            pos.topLeft.x.toFloat() to pos.topLeft.y.toFloat(),
            pos.topRight.x.toFloat() to pos.topRight.y.toFloat(),
            pos.bottomRight.x.toFloat() to pos.bottomRight.y.toFloat(),
            pos.bottomLeft.x.toFloat() to pos.bottomLeft.y.toFloat()
        )
        val metadata = result.ecLevel?.let {
            mapOf("ERROR_CORRECTION_LEVEL" to it)
        } ?: emptyMap()
        return DecodedCode(
            text = text,
            format = formatName(result.format),
            metadata = metadata,
            points = points
        )
    }

    private fun read(
        bitmap: Bitmap,
        multi: Boolean
    ): List<DecodedCode> {
        val active = reader(multi) ?: return emptyList()
        val results = try {
            synchronized(active) { active.read(bitmap) }
        } catch (t: Throwable) {
            // One voided read (v1.0.174): the guard counts it
            // and decides whether the engine is fundamentally
            // broken; the caller falls back to the Java chain
            // for this frame either way.
            guard.onReadFailure()
            return emptyList()
        }
        guard.onReadSuccess()
        // Conversion is per-result: one bad shape drops alone.
        return results.mapNotNull { result ->
            try {
                convert(result)
            } catch (t: Throwable) {
                guard.onResultDropped()
                null
            }
        }
    }

    /** First code in a still bitmap, or null. */
    fun decodeBitmap(bitmap: Bitmap): DecodedCode? =
        read(bitmap, multi = false).firstOrNull()

    /** Every code in a still bitmap (freeze-frame multi-markers). */
    fun decodeBitmapMulti(bitmap: Bitmap): List<DecodedCode> =
        read(bitmap, multi = true)

    // Reusable scratch for the camera path: turning a Y plane
    // into a Bitmap every frame would churn megabytes per second
    // without it.
    private var scratchBitmap: Bitmap? = null
    private var scratchPixels: IntArray? = null
    private var scratchW = 0
    private var scratchH = 0

    /**
     * Decode a camera Y plane (tight width*height bytes). The
     * bitmap is the raw sensor orientation; the engine's own
     * rotation search finds sideways codes and reports positions
     * in this same coordinate space, matching the app's points
     * convention.
     */
    // The scratch bitmap is shared between the analyzer thread
    // (single reads) and the freeze builder (multi reads, from
    // the composition thread): fill and read must hold one lock
    // together, or one caller could read the other's frame —
    // a wrong-but-plausible decode the tracker might even
    // confirm (v1.0.113 audit fix).
    private val yPlaneLock = Any()

    fun decodeYPlane(
        bytes: ByteArray,
        width: Int,
        height: Int
    ): DecodedCode? = synchronized(yPlaneLock) {
        val bitmap = scratchBitmapFor(bytes, width, height)
            ?: return null
        read(bitmap, multi = false).firstOrNull()
    }

    /** Every code in a camera Y plane (freeze-frame markers). */
    fun decodeYPlaneMulti(
        bytes: ByteArray,
        width: Int,
        height: Int
    ): List<DecodedCode> = synchronized(yPlaneLock) {
        val bitmap = scratchBitmapFor(bytes, width, height)
            ?: return emptyList()
        read(bitmap, multi = true)
    }

    private fun scratchBitmapFor(
        bytes: ByteArray,
        width: Int,
        height: Int
    ): Bitmap? {
        if (guard.latched || width <= 0 || height <= 0 ||
            bytes.size < width * height
        ) {
            return null
        }
        return try {
            val bitmap: Bitmap
            val pixels: IntArray
            synchronized(this) {
                if (scratchBitmap == null || scratchW != width ||
                    scratchH != height
                ) {
                    scratchBitmap = Bitmap.createBitmap(
                        width, height, Bitmap.Config.ARGB_8888
                    )
                    scratchPixels = IntArray(width * height)
                    scratchW = width
                    scratchH = height
                }
                bitmap = scratchBitmap!!
                pixels = scratchPixels!!
                for (i in 0 until width * height) {
                    val v = bytes[i].toInt() and 0xFF
                    pixels[i] = (0xFF shl 24) or (v shl 16) or
                        (v shl 8) or v
                }
                bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            }
            bitmap
        } catch (t: Throwable) {
            // Preparing the frame failed (allocation, a bad
            // plane): a per-call fault under the guard, not a
            // construction failure — the read it fed is void,
            // the engine is not (v1.0.174).
            guard.onReadFailure()
            null
        }
    }
}
