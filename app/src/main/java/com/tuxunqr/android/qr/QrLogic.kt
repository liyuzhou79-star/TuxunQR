package com.tuxunqr.android.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.client.result.AddressBookParsedResult
import com.google.zxing.client.result.CalendarParsedResult
import com.google.zxing.client.result.EmailAddressParsedResult
import com.google.zxing.client.result.GeoParsedResult
import com.google.zxing.client.result.ResultParser
import com.google.zxing.client.result.SMSParsedResult
import com.google.zxing.client.result.TelParsedResult
import com.google.zxing.client.result.URIParsedResult
import com.google.zxing.client.result.WifiParsedResult
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** A decoded code: raw text plus the symbology name (QR_CODE, EAN_13, ...). */
data class DecodedCode(
    val text: String,
    val format: String,
    /**
     * What the decoder reported about this decode (error
     * correction level, repairs, ...), extracted by
     * [QrCodec.metadataOf]. A property of the decode event, not
     * of the code: it is never written into history (v1.0.85
     * design card), so results reopened from history carry an
     * empty map and the scan-info section stays hidden.
     */
    val metadata: Map<String, String> = emptyMap(),
    /**
     * Where the decoder saw this code, as (x, y) points in the
     * ORIGINAL frame's pixel coordinates (v1.0.102): every
     * decode attempt maps its result points back through the
     * transform it applied (rotation / crop / mirror), so the
     * scan page's freeze-frame markers can sit on the code.
     * Empty when the decoder reported no points. Like
     * [metadata], a property of the decode event — never
     * written into history.
     */
    val points: List<Pair<Float, Float>> = emptyList()
)

/** What a piece of scanned text means, with the fields actions need. */
sealed interface ScanContent {
    val raw: String

    data class Url(override val raw: String, val url: String) : ScanContent

    data class Wifi(
        override val raw: String,
        val ssid: String,
        val password: String?,
        val security: String,
        val hidden: Boolean
    ) : ScanContent

    data class Contact(
        override val raw: String,
        val name: String,
        val phones: List<String>,
        val emails: List<String>,
        val org: String?,
        val address: String? = null,
        val url: String? = null,
        val note: String? = null
    ) : ScanContent

    data class Phone(override val raw: String, val number: String) : ScanContent

    data class Email(
        override val raw: String,
        val address: String,
        val subject: String?,
        val body: String?
    ) : ScanContent

    data class Sms(
        override val raw: String,
        val number: String,
        val body: String?
    ) : ScanContent

    data class Geo(
        override val raw: String,
        val latitude: Double,
        val longitude: Double,
        val query: String?
    ) : ScanContent

    data class CalendarEvent(
        override val raw: String,
        val title: String,
        val beginMs: Long?,
        val endMs: Long?,
        val location: String?,
        val description: String?,
        /** True when the payload named dates, not moments
         *  (VEVENT DTSTART;VALUE=DATE): the event spans whole
         *  days and must reach the calendar as an all-day event. */
        val allDay: Boolean = false
    ) : ScanContent

    data class PlainText(override val raw: String, val format: String?) : ScanContent

    /**
     * A password-encrypted envelope (v1.0.107, see
     * [SecretEnvelope]): the raw IS the ciphertext. The result
     * page asks for the password and, once unlocked, reclassifies
     * the plaintext and continues as that content.
     */
    data class Encrypted(override val raw: String) : ScanContent

    /**
     * A platform login-authorisation payload (v1.0.121, see
     * [LoginAuthLogic]): the final confirm step can only happen
     * inside the platform's own app, so this content never gets
     * the normal result page — it gets the explain page.
     */
    data class LoginAuth(override val raw: String, val platform: String) : ScanContent
}

object QrCodec {

    /**
     * The app's format set for the Java chain — exactly these
     * 14, the single source both Java hint maps below draw
     * from (v1.0.115: the pixel chain and the camera plan used
     * to carry two hand-copied copies of this list, identical
     * only by discipline). The zxing-cpp engine requests
     * these plus five more the Java library has no readers
     * for: MICRO_QR_CODE and RMQR_CODE (no enum constants at
     * all) and the GS1 DataBar trio (the Java enum carries
     * only the legacy RSS_14 / RSS_EXPANDED names, which this
     * app has never requested); EngineEraChainDrillTest pins
     * the exact relationship so the set cannot quietly grow.
     * DataBar became requestable in v1.0.173, when the cpp
     * wrapper moved in-house and its JNI name table gained
     * the DataBar variant mappings (docs/FORMAT_COVERAGE.md,
     * docs/ZXING_BUILD.md).
     */
    val appFormats: List<BarcodeFormat> = listOf(
        BarcodeFormat.QR_CODE,
        BarcodeFormat.EAN_13,
        BarcodeFormat.EAN_8,
        BarcodeFormat.UPC_A,
        BarcodeFormat.UPC_E,
        BarcodeFormat.CODE_128,
        BarcodeFormat.CODE_39,
        BarcodeFormat.CODE_93,
        BarcodeFormat.ITF,
        BarcodeFormat.CODABAR,
        BarcodeFormat.DATA_MATRIX,
        BarcodeFormat.AZTEC,
        BarcodeFormat.PDF_417,
        BarcodeFormat.MAXICODE
    )

    private val decodeHints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.CHARACTER_SET to "UTF-8",
        DecodeHintType.POSSIBLE_FORMATS to appFormats
    )

    /** Encode any text into a QR BitMatrix. Pure JVM: safe to unit test. */
    fun encodeQrMatrix(
        text: String,
        size: Int = 640,
        ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ecLevel,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 1
        )
        return MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    }

    /** Encode a 1D barcode. [text] must already be validated/normalised. */
    fun encodeBarcodeMatrix(text: String, format: BarcodeFormat, width: Int = 960, height: Int = 360): BitMatrix {
        // 1D codes need real quiet zones on both sides or readers
        // cannot find the start/end guards — margin 10 is the ZXing
        // writer default and round-trips reliably (the QR margin of
        // 1 leaves under a module of quiet zone and EAN/UPC decoders
        // reject the result).
        val hints = mapOf(EncodeHintType.MARGIN to 10)
        return MultiFormatWriter().encode(text, format, width, height, hints)
    }

    /**
     * Encode [text] as a 2D symbology other than QR (Data Matrix,
     * Aztec, PDF417) through the generic writer. PDF417 is naturally
     * rectangular; the others render square.
     */
    fun encodeMatrix(text: String, format: BarcodeFormat, width: Int, height: Int): BitMatrix {
        val hints = mutableMapOf<EncodeHintType, Any>(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 2
        )
        if (format == BarcodeFormat.DATA_MATRIX) {
            // v1.0.197: the writer scales a bare symbol to
            // exactly fill the requested size and drops the
            // quiet zone — a small symbol comes out full-bleed
            // (bbox == canvas, zero white border) and the Java
            // fallback chain cannot find it (measured:
            // "HELLO DM 123" 0/3 at 512/1024/2048; the cpp
            // engine reads it, so this only blinded the
            // fallback). The writer also picks a rectangular
            // symbol whenever the content fits one (32x8 for
            // the same text). Encode at natural size, force a
            // square symbol, and place it centred with a
            // guaranteed quiet zone on every side.
            hints[EncodeHintType.DATA_MATRIX_SHAPE] =
                com.google.zxing.datamatrix.encoder.SymbolShapeHint.FORCE_SQUARE
            val natural = MultiFormatWriter().encode(text, format, 0, 0, hints)
            // Two modules: measured better than one on the
            // degradation drills (perspective L2 still confirms
            // at two modules, fails at one), and two modules of
            // white is what the Java chain needs to find the
            // symbol reliably (bench-verified at all save sizes).
            val quietModules = 2
            val scale = maxOf(
                1,
                minOf(width, height) / (natural.width + 2 * quietModules)
            )
            val out = BitMatrix(width, height)
            val ox = (width - natural.width * scale) / 2
            val oy = (height - natural.height * scale) / 2
            for (y in 0 until natural.height) {
                for (x in 0 until natural.width) {
                    if (natural[x, y]) {
                        out.setRegion(
                            ox + x * scale, oy + y * scale, scale, scale
                        )
                    }
                }
            }
            return out
        }
        return MultiFormatWriter().encode(text, format, width, height, hints)
    }

    /**
     * The display-worthy slice of a ZXing [Result]'s metadata,
     * as plain strings keyed by ResultMetadataType name. The
     * whitelist is deliberate: raw byte segments, AIM symbology
     * identifiers and the PDF417 metadata object are decoder
     * internals, and POSSIBLE_COUNTRY would duplicate the GS1
     * registration-place line with worse wording. One extraction
     * point for every decode path (pixels here, camera frames in
     * QrAndroid). See ScanInfoLogic for what gets displayed.
     */
    fun metadataOf(result: Result): Map<String, String> {
        val all = result.resultMetadata ?: return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (key in DISPLAY_METADATA_KEYS) {
            val value = try {
                all[com.google.zxing.ResultMetadataType.valueOf(key)]
            } catch (e: Exception) {
                null
            }
            if (value != null) out[key] = value.toString()
        }
        return out
    }

    private val DISPLAY_METADATA_KEYS = listOf(
        "ERROR_CORRECTION_LEVEL",
        "ERRORS_CORRECTED",
        "ERASURES_CORRECTED",
        "UPC_EAN_EXTENSION"
    )

    /**
     * A decode's result points carried back into the original
     * image's coordinates (v1.0.102): [mapPoint] undoes whatever
     * transform the winning attempt applied to its source
     * (rotation, crop offset, mirror), so every decode path
     * reports positions in one shared space — the space the
     * freeze-frame markers are drawn in.
     */
    fun pointsOf(
        result: Result,
        mapPoint: (Float, Float) -> Pair<Float, Float> = { x, y -> x to y }
    ): List<Pair<Float, Float>> {
        val pts = result.resultPoints ?: return emptyList()
        return pts.filterNotNull().map { mapPoint(it.x, it.y) }
    }

    /**
     * Decode a code from packed ARGB pixels. Pure JVM: safe to unit test.
     *
     * v1.0.101 (misreport-chain audit): a still image gets no
     * cross-frame confirmation — there is only one frame — so a
     * one-dimensional hit has to survive a second, independent
     * look before it is believed: the luminance is rescaled by
     * [STILL_VERIFY_SCALE] and run through the same attempt
     * chain, and only an identical (text + format) result is
     * accepted. Measured on the texture family that fakes out
     * the camera path: 2 of 120 perspective-texture stills
     * decoded an ITF fake at full size, 0 of them survived the
     * rescale check, and all 13 real formats survived it. (The
     * other candidate — Hybrid vs GlobalHistogram agreement —
     * was measured and rejected: both binarizers threshold a
     * high-contrast texture to the same binary image, so the
     * fakes agreed 2/2 and a real PDF417 was wrongly killed.)
     * Two-dimensional hits skip the check: their formats carry
     * error-correction structure, no texture fake has ever been
     * observed for them on either path, and a marginal photo is
     * where a rescale re-decode is most likely to lose a real
     * code. A failed check is reported exactly like "no code in
     * this image" on all three import routes (gallery,
     * clipboard, shared image — all funnel through here).
     *
     * v1.0.130 (save-path audit): the check now tries up to
     * three resample geometries (see STILL_VERIFY_GEOMETRIES) —
     * the single floor-sampled copy was measured rejecting
     * genuine dense 1D saves whose bars its phase destroyed.
     * The rule itself is unchanged: a hit still needs an
     * identical re-decode under a different geometry.
     */
    fun decodeFromPixels(pixels: IntArray, width: Int, height: Int): DecodedCode? {
        val hit = decodeChain(pixels, width, height) ?: return null
        if (hit.format !in STILL_VERIFY_FORMATS) return hit
        val luminance = try {
            RGBLuminanceSource(width, height, pixels).matrix
        } catch (e: Exception) {
            null
        }
        if (luminance == null || luminance.size != width * height) {
            // Cannot happen for a source the chain just decoded;
            // if it ever did, keep the hit rather than break the
            // import on an internal edge.
            return hit
        }
        // The hit must re-decode, same text and format, under a
        // resampled geometry — never the native one twice. The
        // first geometry is the v1.0.101 floor-sampled 0.85 copy.
        // v1.0.130 adds two centre-sampled copies (0.85, 0.78):
        // the save-path audit measured the floor copy's phase
        // destroying dense genuine codes (an ITF of 10+ digits
        // saved at 512 px is unreadable in the floor copy even
        // to a bare reader, while centre-sampled copies of the
        // same image read fine), so a single sampling was
        // rejecting real codes the first pass had read correctly.
        for ((factor, centre) in STILL_VERIFY_GEOMETRIES) {
            val scaled = if (centre) {
                resampleLuminanceCentre(
                    luminance, width, height, factor
                )
            } else {
                downscaleLuminance(luminance, width, height, factor)
            }
            val scaledPixels = IntArray(scaled.width * scaled.height) { i ->
                val v = scaled.bytes[i].toInt() and 0xFF
                (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
            val again = decodeChain(
                scaledPixels, scaled.width, scaled.height
            )
            if (again != null && again.text == hit.text &&
                again.format == hit.format
            ) {
                return hit
            }
        }
        return null
    }

    /** Rescale-verification factor for still-image 1D hits (v1.0.101). */
    private const val STILL_VERIFY_SCALE = 0.85

    /**
     * Verify geometries for still-image 1D hits, tried in order:
     * (factor, centre-sampled?). The floor-sampled 0.85 of
     * v1.0.101 stays first so its measured behaviour is the
     * common path; the centre-sampled copies only run when it
     * could not confirm a hit.
     */
    private val STILL_VERIFY_GEOMETRIES = listOf(
        STILL_VERIFY_SCALE to false,
        STILL_VERIFY_SCALE to true,
        0.78 to true
    )

    /** One-dimensional formats: the texture-vulnerable family. */
    private val STILL_VERIFY_FORMATS = setOf(
        "EAN_13", "EAN_8", "UPC_A", "UPC_E",
        "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR"
    )

    /**
     * Every code in a still image (v1.0.143), for the gallery
     * import multi-code picker. The single-code entry above
     * returns the first hit of a long attempt chain; a picture
     * holding several codes needs them all, with positions.
     * Sources mirror the camera multi pass (plain + inverted)
     * plus the GlobalHistogram look the still chain uses:
     * GenericMultipleBarcodeReader over Hybrid, GlobalHistogram
     * and inverted-Hybrid, merged by (text + format), first
     * occurrence wins.
     *
     * One-dimensional hits carry the same still-image burden of
     * proof as the single path (v1.0.101): a texture can fake a
     * 1D code in one look, so each 1D code must reappear — same
     * text and format — in a multi pass over at least one
     * resampled geometry (the same [STILL_VERIFY_GEOMETRIES]
     * the single path verifies against). Two-dimensional codes
     * pass on their error-correction structure, as before.
     * Points are in the fed image's own coordinates (no source
     * here is transformed). An empty list means "no code found",
     * never an error.
     */
    fun decodeMultipleFromPixels(
        pixels: IntArray,
        width: Int,
        height: Int
    ): List<DecodedCode> {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return emptyList()
        }
        val found = multiPass(pixels, width, height)
        if (found.isEmpty()) return emptyList()
        val oneDimensional = found.filter {
            it.format in STILL_VERIFY_FORMATS
        }
        if (oneDimensional.isEmpty()) return found
        val luminance = try {
            RGBLuminanceSource(width, height, pixels).matrix
        } catch (e: Exception) {
            null
        }
        if (luminance == null || luminance.size != width * height) {
            // Cannot happen for a source the pass just decoded;
            // if it ever did, keep the hits rather than break
            // the import on an internal edge.
            return found
        }
        val confirmed = HashSet<Pair<String, String>>()
        for ((factor, centre) in STILL_VERIFY_GEOMETRIES) {
            if (confirmed.size == oneDimensional.size) break
            val scaled = if (centre) {
                resampleLuminanceCentre(luminance, width, height, factor)
            } else {
                downscaleLuminance(luminance, width, height, factor)
            }
            val scaledPixels = IntArray(scaled.width * scaled.height) { i ->
                val v = scaled.bytes[i].toInt() and 0xFF
                (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
            for (code in multiPass(scaledPixels, scaled.width, scaled.height)) {
                confirmed.add(code.text to code.format)
            }
        }
        return found.filter {
            it.format !in STILL_VERIFY_FORMATS ||
                (it.text to it.format) in confirmed
        }
    }

    /** One multi-code sweep over the three still sources. */
    private fun multiPass(
        pixels: IntArray,
        width: Int,
        height: Int
    ): List<DecodedCode> {
        val source = RGBLuminanceSource(width, height, pixels)
        val reader = MultiFormatReader().apply { setHints(decodeHints) }
        val multi = com.google.zxing.multi.GenericMultipleBarcodeReader(reader)
        fun run(makeBitmap: () -> BinaryBitmap): List<DecodedCode> {
            return try {
                multi.decodeMultiple(makeBitmap()).map { result ->
                    DecodedCode(
                        result.text,
                        result.barcodeFormat?.name ?: "QR_CODE",
                        metadataOf(result),
                        pointsOf(result)
                    )
                }
            } catch (e: Exception) {
                emptyList()
            } finally {
                reader.reset()
            }
        }
        val out = LinkedHashMap<Pair<String, String>, DecodedCode>()
        for (code in run { BinaryBitmap(HybridBinarizer(source)) }) {
            out[code.text to code.format] = code
        }
        for (code in run { BinaryBitmap(GlobalHistogramBinarizer(source)) }) {
            out[code.text to code.format] = code
        }
        for (code in run { BinaryBitmap(HybridBinarizer(source.invert())) }) {
            out[code.text to code.format] = code
        }
        return out.values.toList()
    }

    /**
     * Nearest-neighbour downscale of a tightly packed luminance
     * plane (v1.0.101): output pixel (x, y) samples input
     * ((x / factor), (y / factor)), clamped to the plane — the
     * exact sampling the verification measurements used. Pure
     * and hand-checkable.
     */
    fun downscaleLuminance(
        src: ByteArray, width: Int, height: Int, factor: Double
    ): FrameRotation.Rotated {
        val newWidth = (width * factor).toInt().coerceAtLeast(1)
        val newHeight = (height * factor).toInt().coerceAtLeast(1)
        val out = ByteArray(newWidth * newHeight)
        for (dy in 0 until newHeight) {
            val sy = (dy / factor).toInt().coerceAtMost(height - 1)
            for (dx in 0 until newWidth) {
                val sx = (dx / factor).toInt().coerceAtMost(width - 1)
                out[dy * newWidth + dx] = src[sy * width + sx]
            }
        }
        return FrameRotation.Rotated(out, newWidth, newHeight)
    }

    /**
     * Centre-sampled nearest resample of a luminance plane
     * (v1.0.130): output pixel (x, y) samples the input pixel
     * under its centre, (((x + 0.5) / factor), ((y + 0.5) /
     * factor)) — the sampling a bitmap scaler uses, and a
     * different phase from [downscaleLuminance]'s floor rule.
     * Same output dimensions as [downscaleLuminance] at the
     * same factor.
     */
    fun resampleLuminanceCentre(
        src: ByteArray, width: Int, height: Int, factor: Double
    ): FrameRotation.Rotated {
        val newWidth = (width * factor).toInt().coerceAtLeast(1)
        val newHeight = (height * factor).toInt().coerceAtLeast(1)
        val out = ByteArray(newWidth * newHeight)
        for (dy in 0 until newHeight) {
            val sy = ((dy + 0.5) / factor).toInt()
                .coerceAtMost(height - 1)
            for (dx in 0 until newWidth) {
                val sx = ((dx + 0.5) / factor).toInt()
                    .coerceAtMost(width - 1)
                out[dy * newWidth + dx] = src[sy * width + sx]
            }
        }
        return FrameRotation.Rotated(out, newWidth, newHeight)
    }

    /** The still-image attempt chain (the v1.0.87 sequence, unchanged). */
    private fun decodeChain(pixels: IntArray, width: Int, height: Int): DecodedCode? {
        val source = RGBLuminanceSource(width, height, pixels)
        val reader = MultiFormatReader().apply { setHints(decodeHints) }
        fun attempt(
            mapPoint: (Float, Float) -> Pair<Float, Float> = { x, y -> x to y },
            makeBitmap: () -> BinaryBitmap
        ): DecodedCode? {
            return try {
                val result: Result = reader.decodeWithState(makeBitmap())
                DecodedCode(
                    result.text,
                    result.barcodeFormat?.name ?: "QR_CODE",
                    metadataOf(result),
                    pointsOf(result, mapPoint)
                )
            } catch (e: Exception) {
                // try the next attempt
                null
            } finally {
                reader.reset()
            }
        }
        attempt { BinaryBitmap(HybridBinarizer(source)) }?.let { return it }
        attempt { BinaryBitmap(GlobalHistogramBinarizer(source)) }?.let { return it }
        attempt { BinaryBitmap(HybridBinarizer(source.invert())) }?.let { return it }
        // v1.0.134 (screen-capture drill): the half-size looks,
        // the same measured set the camera chain gained (see
        // decodeFromYPlane). A still image is one-shot, so they
        // run unconditionally, ahead of the rotated passes —
        // screen captures and compressed prints are common
        // imports. None of the looks moves a pixel; the points
        // are scaled back into the image's space.
        val nativeLuminance = try {
            source.matrix
        } catch (e: Exception) {
            null
        }
        if (nativeLuminance != null && nativeLuminance.size == width * height) {
            try {
                // v1.0.135 (print drill): flat-field and the
                // plain blur, the same two measured looks the
                // camera chain gained (see decodeFromYPlane).
                val flat = FrameEnhance.flatField(
                    nativeLuminance, width, height
                )
                val flatSource = PlanarYUVLuminanceSource(
                    flat, width, height, 0, 0, width, height, false
                )
                attempt { BinaryBitmap(HybridBinarizer(flatSource)) }
                    ?.let { return it }
                val blurredFull = FrameEnhance.boxBlur3(
                    nativeLuminance, width, height
                )
                val blurFullSource = PlanarYUVLuminanceSource(
                    blurredFull, width, height,
                    0, 0, width, height, false
                )
                attempt { BinaryBitmap(HybridBinarizer(blurFullSource)) }
                    ?.let { return it }
                val half = resampleLuminanceCentre(
                    nativeLuminance, width, height, 0.5
                )
                if (half.width in 1 until width && half.height in 1 until height) {
                    val sx = width.toFloat() / half.width
                    val sy = height.toFloat() / half.height
                    val halfMap: (Float, Float) -> Pair<Float, Float> =
                        { x, y -> (x * sx) to (y * sy) }
                    val halfSource = PlanarYUVLuminanceSource(
                        half.bytes, half.width, half.height,
                        0, 0, half.width, half.height, false
                    )
                    attempt(halfMap) {
                        BinaryBitmap(HybridBinarizer(halfSource))
                    }?.let { return it }
                    attempt(halfMap) {
                        BinaryBitmap(GlobalHistogramBinarizer(halfSource))
                    }?.let { return it }
                    val blurHalf = resampleLuminanceCentre(
                        blurredFull, width, height, 0.5
                    )
                    val blurSource = PlanarYUVLuminanceSource(
                        blurHalf.bytes, blurHalf.width, blurHalf.height,
                        0, 0, blurHalf.width, blurHalf.height, false
                    )
                    attempt(halfMap) {
                        BinaryBitmap(HybridBinarizer(blurSource))
                    }?.let { return it }
                }
            } catch (e: Exception) {
                // best-effort looks; the rotated passes still run
            }
        }
        // v1.0.87 drill: the pixel path used to stop at the three
        // attempts above — a sideways barcode photo or a small
        // centred code had no rotated / centre-crop pass here,
        // unlike the camera path (the drill's sideways EAN-13
        // returned null). The extra passes run only when the
        // classic three all missed (gallery import is one-shot,
        // so the cost is fine) and reuse the camera path's proven
        // machinery: byte-level rotation via FrameRotation —
        // RGBLuminanceSource.rotateCounterClockwise() throws in
        // ZXing 3.5.3, exactly like the YUV one did (v1.0.85) —
        // and a hand-cut centre crop from CenterCropLogic's rect
        // (no unverified library transform anywhere).
        val luminance = try {
            source.matrix
        } catch (e: Exception) {
            null
        }
        if (luminance != null && luminance.size == width * height) {
            var rotated = FrameRotation.Rotated(luminance, width, height)
            repeat(3) { turn ->
                rotated = FrameRotation.rotateCounterClockwise(
                    rotated.bytes, rotated.width, rotated.height
                )
                val turned = PlanarYUVLuminanceSource(
                    rotated.bytes, rotated.width, rotated.height,
                    0, 0, rotated.width, rotated.height, false
                )
                val rw = rotated.width
                val rh = rotated.height
                val turns = turn + 1
                attempt({ x, y ->
                    FreezeGeometry.unrotateCcwPoint(x, y, rw, rh, turns)
                }) { BinaryBitmap(HybridBinarizer(turned)) }?.let { return it }
            }
        }
        val rect = CenterCropLogic.centerRect(width, height)
        if (rect.width in 1 until width || rect.height in 1 until height) {
            val cropped = IntArray(rect.width * rect.height)
            for (y in 0 until rect.height) {
                System.arraycopy(
                    pixels, (rect.top + y) * width + rect.left,
                    cropped, y * rect.width, rect.width
                )
            }
            val cropSource = RGBLuminanceSource(rect.width, rect.height, cropped)
            val cropMap: (Float, Float) -> Pair<Float, Float> =
                { x, y -> (x + rect.left) to (y + rect.top) }
            attempt(cropMap) { BinaryBitmap(HybridBinarizer(cropSource)) }?.let { return it }
            attempt(cropMap) { BinaryBitmap(HybridBinarizer(cropSource.invert())) }?.let { return it }
        }
        // Mirrored pass (v1.0.88): same FrameFlip as the camera
        // path's MIRRORED attempt, on the luminance bytes already
        // extracted above. Import is one-shot, so no frequency
        // gate; the inverted variant follows (mirrored
        // white-on-black codes need flip + invert together).
        if (luminance != null && luminance.size == width * height) {
            val flipped = FrameFlip.flipHorizontal(luminance, width, height)
            val flipSource = PlanarYUVLuminanceSource(
                flipped.bytes, flipped.width, flipped.height,
                0, 0, flipped.width, flipped.height, false
            )
            val flipMap: (Float, Float) -> Pair<Float, Float> =
                { x, y -> FreezeGeometry.flipX(x, width) to y }
            attempt(flipMap) { BinaryBitmap(HybridBinarizer(flipSource)) }?.let { return it }
            attempt(flipMap) { BinaryBitmap(HybridBinarizer(flipSource.invert())) }?.let { return it }
        }
        return null
    }

    /**
     * The camera decode-attempt sequence, as a pure function of
     * the tightly packed Y plane (v1.0.87). It used to live inside
     * QrAndroid's ImageProxy handling, where no unit test could
     * reach it — the structural reason the dead ROTATED attempt
     * of v1.0.85 survived so long. QrAndroid now only copies the
     * plane out (its crash-safety contract) and delegates here,
     * so the drill tests exercise this exact code. Attempts follow
     * [DecodePlan]; hints are the camera set, unchanged.
     */
    fun decodeFromYPlane(
        bytes: ByteArray,
        width: Int,
        height: Int,
        tryInverted: Boolean = true,
        frameIndex: Long = 0L
    ): DecodedCode? {
        if (width <= 0 || height <= 0 || bytes.size < width * height) return null
        val reader = MultiFormatReader().apply { setHints(cameraPlanHints) }
        fun tryDecode(
            source: LuminanceSource,
            mapPoint: (Float, Float) -> Pair<Float, Float> = { x, y -> x to y },
            global: Boolean = false
        ): DecodedCode? {
            return try {
                val result = reader.decodeWithState(
                    BinaryBitmap(
                        if (global) GlobalHistogramBinarizer(source)
                        else HybridBinarizer(source)
                    )
                )
                DecodedCode(
                    result.text,
                    result.barcodeFormat?.name ?: "QR_CODE",
                    metadataOf(result),
                    pointsOf(result, mapPoint)
                )
            } catch (e: Exception) {
                null
            } finally {
                reader.reset()
            }
        }
        try {
            for (attempt in DecodePlan.attemptsFor(frameIndex, tryInverted)) {
                when (attempt) {
                    DecodePlan.Attempt.NORMAL -> {
                        val source = PlanarYUVLuminanceSource(
                            bytes, width, height, 0, 0, width, height, false
                        )
                        tryDecode(source)?.let { return it }
                        // v1.0.134 (screen-capture drill): extra
                        // looks, only on full-plan frames and
                        // only when the plain look missed, so a
                        // clean frame costs nothing extra (the set
                        // grew by two in v1.0.135, marked below).
                        // Measured
                        // basis (Java chain, synthetic 1280x720
                        // screen shots): the GlobalHistogram look
                        // rescues Data Matrix under moire and
                        // crushed contrast that the Hybrid look
                        // misses outright (0/6 -> 6/6, 2/6 -> 6/6);
                        // the half-size look rescues crushed Data
                        // Matrix too and tops moire QR up to 6/6;
                        // the blurred half-size look is the only
                        // one that touches heavy moire at all
                        // (QR 0/6 -> 3/6). None of the looks moves
                        // a pixel — the half-size ones only scale
                        // result points back into frame space.
                        // Guarded like every extra attempt.
                        //
                        // Scheduling (v1.0.152, low-light drill):
                        // the looks also run on every DARK frame
                        // (mean luminance below DecodePlan
                        // .DARK_LOOKS_MAX_MEAN_LUMINANCE), not
                        // just full-plan frames. Measured: in the
                        // dark the plain look misses 1D / Data
                        // Matrix codes outright, so with the old
                        // 1-in-4 cadence their hits landed only
                        // on full-plan frames and a 1D code
                        // confirmed at frame 8 instead of 2 —
                        // while the same looks, run every frame,
                        // hit 14/14. The look set, their order
                        // and their place inside NORMAL are
                        // unchanged; bright frames are byte-for-
                        // byte the old behaviour (the luminance
                        // is only sampled on non-full-plan
                        // frames, where the gate used to say no).
                        val fullPlanFrame =
                            frameIndex % DecodePlan.FULL_PLAN_EVERY == 0L
                        if (fullPlanFrame ||
                            averageLuminance(bytes) <
                            DecodePlan.DARK_LOOKS_MAX_MEAN_LUMINANCE
                        ) {
                            tryDecode(source, global = true)?.let { return it }
                            try {
                                // v1.0.135 (print drill): two more
                                // measured looks ahead of the
                                // half-size set — flat-field for
                                // uneven light (shadowed and
                                // creased 1D codes 0/6 -> 6/6) and
                                // the plain blur for low-resolution
                                // print staircases (1D codes
                                // 0/6 -> 6/6). Neither moves a
                                // pixel, so both report points in
                                // frame space directly.
                                val flat = FrameEnhance.flatField(
                                    bytes, width, height
                                )
                                val flatSource = PlanarYUVLuminanceSource(
                                    flat, width, height,
                                    0, 0, width, height, false
                                )
                                tryDecode(flatSource)?.let { return it }
                                val blurredFull = FrameEnhance.boxBlur3(
                                    bytes, width, height
                                )
                                val blurFullSource = PlanarYUVLuminanceSource(
                                    blurredFull, width, height,
                                    0, 0, width, height, false
                                )
                                tryDecode(blurFullSource)?.let { return it }
                                val half = resampleLuminanceCentre(
                                    bytes, width, height, 0.5
                                )
                                if (half.width in 1 until width &&
                                    half.height in 1 until height
                                ) {
                                    val sx = width.toFloat() / half.width
                                    val sy = height.toFloat() / half.height
                                    val halfMap: (Float, Float) -> Pair<Float, Float> =
                                        { x, y -> (x * sx) to (y * sy) }
                                    val halfSource = PlanarYUVLuminanceSource(
                                        half.bytes, half.width, half.height,
                                        0, 0, half.width, half.height, false
                                    )
                                    tryDecode(halfSource, halfMap)?.let { return it }
                                    val blurHalf = resampleLuminanceCentre(
                                        blurredFull, width, height, 0.5
                                    )
                                    val blurSource = PlanarYUVLuminanceSource(
                                        blurHalf.bytes, blurHalf.width,
                                        blurHalf.height, 0, 0,
                                        blurHalf.width, blurHalf.height, false
                                    )
                                    tryDecode(blurSource, halfMap)?.let { return it }
                                }
                            } catch (e: Exception) {
                                // best-effort looks; the frame goes
                                // on to the remaining attempts
                            }
                        }
                    }
                    DecodePlan.Attempt.ROTATED -> {
                        // The plain orientation already failed; try
                        // the other three for sideways 1D barcodes.
                        // The rotation is done on the bytes
                        // themselves (FrameRotation):
                        // PlanarYUVLuminanceSource cannot rotate —
                        // its inherited rotateCounterClockwise()
                        // always throws, which used to kill the
                        // whole frame here and silently swallow the
                        // CENTER_CROP and INVERTED attempts behind
                        // this one (v1.0.85). The whole attempt is
                        // guarded like CENTER_CROP, so one bad
                        // orientation can never take the remaining
                        // attempts with it.
                        try {
                            var rotated = FrameRotation.Rotated(bytes, width, height)
                            repeat(3) { turn ->
                                rotated = FrameRotation.rotateCounterClockwise(
                                    rotated.bytes, rotated.width, rotated.height
                                )
                                val source = PlanarYUVLuminanceSource(
                                    rotated.bytes, rotated.width, rotated.height,
                                    0, 0, rotated.width, rotated.height, false
                                )
                                // Points come back in the rotated
                                // image's space; un-rotate them into
                                // the frame's (v1.0.102).
                                val rw = rotated.width
                                val rh = rotated.height
                                val turns = turn + 1
                                tryDecode(source, mapPoint = { x, y ->
                                    FreezeGeometry.unrotateCcwPoint(x, y, rw, rh, turns)
                                })?.let { return it }
                            }
                        } catch (e: Exception) {
                            // best-effort attempt; the frame goes on
                            // to the remaining attempts
                        }
                    }
                    DecodePlan.Attempt.CENTER_CROP -> {
                        // Distant small code: decode the frame
                        // centre (where the viewfinder sits) on its
                        // own. Rect geometry is clamped by
                        // CenterCropLogic; construction is still
                        // guarded so a bad rect only skips this
                        // pass, never the whole frame.
                        val rect = CenterCropLogic.centerRect(width, height)
                        if (rect.width in 1 until width || rect.height in 1 until height) {
                            val cropped = try {
                                PlanarYUVLuminanceSource(
                                    bytes, width, height,
                                    rect.left, rect.top, rect.width, rect.height,
                                    false
                                )
                            } catch (e: Exception) {
                                null
                            }
                            if (cropped != null) {
                                // Crop points are relative to the
                                // rect; shift them into the frame's
                                // space (v1.0.102). Inversion does
                                // not move pixels, so both passes
                                // share the mapping.
                                val cropMap: (Float, Float) -> Pair<Float, Float> =
                                    { x, y -> (x + rect.left) to (y + rect.top) }
                                tryDecode(cropped, cropMap)?.let { return it }
                                if (tryInverted) {
                                    tryDecode(cropped.invert(), cropMap)?.let { return it }
                                }
                            }
                        }
                    }
                    DecodePlan.Attempt.MIRRORED -> {
                        // Mirrored codes (shot through a mirror,
                        // front-camera preview screenshots): most
                        // formats read them natively and never get
                        // here; Data Matrix and PDF417 do not
                        // (v1.0.88 measurements). Flip the bytes
                        // (FrameFlip) and retry; the inverted
                        // sub-pass covers mirrored white-on-black
                        // codes, which need flip + invert together.
                        // Guarded like the other extra attempts.
                        try {
                            val flipped = FrameFlip.flipHorizontal(bytes, width, height)
                            val source = PlanarYUVLuminanceSource(
                                flipped.bytes, flipped.width, flipped.height,
                                0, 0, flipped.width, flipped.height, false
                            )
                            // Points come back in the flipped
                            // image's space; mirror them back into
                            // the frame's (v1.0.102).
                            val flipMap: (Float, Float) -> Pair<Float, Float> =
                                { x, y -> FreezeGeometry.flipX(x, width) to y }
                            tryDecode(source, flipMap)?.let { return it }
                            if (tryInverted) {
                                tryDecode(source.invert(), flipMap)?.let { return it }
                            }
                        } catch (e: Exception) {
                            // best-effort attempt; the frame goes on
                        }
                    }
                    DecodePlan.Attempt.INVERTED -> {
                        val inverted = PlanarYUVLuminanceSource(
                            bytes, width, height, 0, 0, width, height, false
                        ).invert()
                        tryDecode(inverted)?.let { return it }
                    }
                }
            }
        } catch (e: Exception) {
            // one frame's failure is just "nothing decoded"
            return null
        } finally {
            reader.reset()
        }
        return null
    }

    /**
     * Every code in one camera frame (v1.0.102), for the
     * freeze-frame multi-marker flow. The per-frame path stays
     * single-result (decodeFromYPlane — cheaper, and the
     * confirmation tracker only needs one stream); this runs
     * once, on the confirming frame, when the page freezes.
     *
     * Measured basis: ZXing's GenericMultipleBarcodeReader
     * under this app's hint set found all three codes (two QR
     * + one EAN) in a synthetic 1280x720 frame, each with
     * result points whose average lands within ~10 px of the
     * code's true centre. Two sources are tried — plain and
     * inverted — and merged (a white-on-black code only reads
     * inverted); duplicates by (text + format) collapse. Points
     * are reported in the frame's own coordinates (no transform
     * is applied to these sources, so no mapping is needed).
     * An empty list means "no code found", never an error.
     */
    fun decodeMultipleFromYPlane(
        bytes: ByteArray,
        width: Int,
        height: Int,
        tryInverted: Boolean = true
    ): List<DecodedCode> {
        if (width <= 0 || height <= 0 || bytes.size < width * height) return emptyList()
        val reader = MultiFormatReader().apply { setHints(cameraPlanHints) }
        val multi = com.google.zxing.multi.GenericMultipleBarcodeReader(reader)
        fun run(source: LuminanceSource): List<DecodedCode> {
            return try {
                multi.decodeMultiple(BinaryBitmap(HybridBinarizer(source))).map { result ->
                    DecodedCode(
                        result.text,
                        result.barcodeFormat?.name ?: "QR_CODE",
                        metadataOf(result),
                        pointsOf(result)
                    )
                }
            } catch (e: Exception) {
                emptyList()
            } finally {
                reader.reset()
            }
        }
        val out = LinkedHashMap<Pair<String, String>, DecodedCode>()
        try {
            val plain = PlanarYUVLuminanceSource(
                bytes, width, height, 0, 0, width, height, false
            )
            for (code in run(plain)) out[code.text to code.format] = code
            if (tryInverted) {
                val inverted = PlanarYUVLuminanceSource(
                    bytes, width, height, 0, 0, width, height, false
                ).invert()
                for (code in run(inverted)) out[code.text to code.format] = code
            }
        } catch (e: Exception) {
            // a failed multi pass just means fewer markers
        }
        return out.values.toList()
    }

    /** The camera path's hint set (moved here with [decodeFromYPlane], contents unchanged). */
    private val cameraPlanHints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to appFormats
    )

    /** Render a BitMatrix into packed ARGB pixels (black on white). */
    fun matrixToPixels(matrix: BitMatrix, black: Int = 0xFF000000.toInt(), white: Int = 0xFFFFFFFF.toInt()): IntArray {
        val pixels = IntArray(matrix.width * matrix.height)
        for (y in 0 until matrix.height) {
            val offset = y * matrix.width
            for (x in 0 until matrix.width) {
                pixels[offset + x] = if (matrix[x, y]) black else white
            }
        }
        return pixels
    }
}

/** Percent-decodes a URI component value (UTF-8). */
private fun percentDecode(value: String): String {
    if (!value.contains('%')) return value
    val bytes = mutableListOf<Byte>()
    var i = 0
    while (i < value.length) {
        val c = value[i]
        val decoded = if (c == '%' && i + 2 < value.length) {
            value.substring(i + 1, i + 3).toIntOrNull(16)
        } else {
            null
        }
        if (decoded != null) {
            bytes.add(decoded.toByte())
            i += 3
        } else {
            c.toString().toByteArray(Charsets.UTF_8).forEach { bytes.add(it) }
            i++
        }
    }
    return String(bytes.toByteArray(), Charsets.UTF_8)
}

/**
 * ZXing's geo parser hands back the raw query segment of the
 * geo: URI — for the standard `?q=<place>` shape that is the
 * literal text "q=%E5%A4%96…" (prefix and percent-encoding
 * included), not the place name. Strip the q= prefix and
 * percent-decode so [ScanContent.Geo.query] is the place name
 * everywhere it is shown or re-used (v1.0.164).
 */
private fun normalizeGeoQuery(query: String?): String? {
    val raw = query?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val stripped = if (raw.startsWith("q=", ignoreCase = true)) {
        raw.substring(2)
    } else {
        raw
    }
    return percentDecode(stripped).trim().takeIf { it.isNotEmpty() }
}

/** Classify scanned text using ZXing's own result parsers. */
fun classifyContent(raw: String, format: String?): ScanContent {
    // Encrypted envelopes first (v1.0.107): the prefix is the
    // whole claim; anything TXE1-shaped goes to the unlock page,
    // which reports honestly when it cannot be opened.
    if (SecretEnvelope.isEnvelope(raw)) {
        return ScanContent.Encrypted(raw)
    }
    // Login-authorisation payloads next (v1.0.121): they are URLs
    // too, so they must be claimed before the generic parse below
    // turns them into openable links.
    LoginAuthLogic.detect(raw)?.let {
        return ScanContent.LoginAuth(raw, it)
    }
    // mailto: is split by hand — ZXing's parser does not reliably
    // extract the subject/body query parameters, and the result
    // page needs them.
    if (raw.startsWith("mailto:", ignoreCase = true)) {
        val rest = raw.substring(7)
        val queryStart = rest.indexOf('?')
        val address = if (queryStart >= 0) rest.substring(0, queryStart) else rest
        if (address.isNotBlank()) {
            var subject: String? = null
            var body: String? = null
            if (queryStart >= 0) {
                for (pair in rest.substring(queryStart + 1).split('&')) {
                    val eq = pair.indexOf('=')
                    if (eq <= 0) continue
                    val value = percentDecode(pair.substring(eq + 1))
                    when (pair.substring(0, eq).lowercase()) {
                        "subject" -> subject = value
                        "body" -> body = value
                    }
                }
            }
            return ScanContent.Email(raw, percentDecode(address), subject, body)
        }
    }
    val barcodeFormat = try {
        format?.let { BarcodeFormat.valueOf(it) }
    } catch (e: Exception) {
        null
    }
    val parsed = try {
        ResultParser.parseResult(Result(raw, null, null, barcodeFormat ?: BarcodeFormat.QR_CODE))
    } catch (e: Exception) {
        null
    }
    return when (parsed) {
        is WifiParsedResult -> ScanContent.Wifi(
            raw = raw,
            ssid = parsed.ssid ?: "",
            password = parsed.password,
            security = parsed.networkEncryption ?: "nopass",
            hidden = parsed.isHidden
        )
        is AddressBookParsedResult -> ScanContent.Contact(
            raw = raw,
            name = parsed.names?.firstOrNull().orEmpty(),
            phones = parsed.phoneNumbers?.filterNotNull() ?: emptyList(),
            emails = parsed.emails?.filterNotNull() ?: emptyList(),
            org = parsed.org,
            address = parsed.addresses?.filterNotNull()?.firstOrNull(),
            url = parsed.getURLs()?.filterNotNull()?.firstOrNull(),
            note = parsed.note
        )
        is TelParsedResult -> ScanContent.Phone(raw, parsed.number ?: "")
        is EmailAddressParsedResult -> ScanContent.Email(
            raw = raw,
            address = parsed.tos?.firstOrNull() ?: parsed.emailAddress ?: "",
            subject = parsed.subject,
            body = parsed.body
        )
        is SMSParsedResult -> ScanContent.Sms(
            raw = raw,
            number = parsed.numbers?.firstOrNull() ?: "",
            body = parsed.body
        )
        is GeoParsedResult -> ScanContent.Geo(
            raw = raw,
            latitude = parsed.latitude,
            longitude = parsed.longitude,
            query = normalizeGeoQuery(parsed.query)
        )
        is CalendarParsedResult -> ScanContent.CalendarEvent(
            raw = raw,
            title = parsed.summary ?: "",
            beginMs = parsed.start?.time,
            endMs = parsed.end?.time,
            location = parsed.location,
            description = parsed.description,
            allDay = parsed.isStartAllDay
        )
        is URIParsedResult -> {
            // 2D symbologies (QR, Data Matrix, Aztec, PDF417) carry
            // real URL payloads, so they classify as openable URLs.
            // 1D product barcodes stay plain text: their digits can
            // happen to parse as a URI and must not become links.
            if (barcodeFormat == null ||
                barcodeFormat == BarcodeFormat.QR_CODE ||
                barcodeFormat == BarcodeFormat.DATA_MATRIX ||
                barcodeFormat == BarcodeFormat.AZTEC ||
                barcodeFormat == BarcodeFormat.PDF_417
            ) {
                ScanContent.Url(raw, parsed.uri)
            } else {
                ScanContent.PlainText(raw, format)
            }
        }
        else -> ScanContent.PlainText(raw, format)
    }
}

/**
 * Generic URL auto-open gate (v1.0.224): a fresh decode opens in
 * the browser only when it is an ordinary URL. Payment
 * collection codes are excluded — they classify as Url too
 * (Alipay https, wxp://, weixin://wxpay/), so without this gate
 * the URL habit would snatch them into the browser and the
 * result page's payment banner (with its honest missing-app
 * message) and payment auto-open would never be reached. Login
 * codes need no such exclusion: they classify as LoginAuth,
 * not Url, and never arrive here as one.
 */
fun shouldAutoOpenUrl(raw: String, content: ScanContent): Boolean =
    content is ScanContent.Url && PaymentCodeLogic.detect(raw) == null

object QrBuilders {

    private fun escapeWifiField(value: String): String =
        value.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")

    /** Build the standard WIFI: payload understood by every scanner. */
    fun buildWifi(ssid: String, password: String?, security: String, hidden: Boolean = false): String {
        val enc = when (security.uppercase()) {
            "WPA", "WPA2", "WPA2-EAP" -> "WPA"
            "WEP" -> "WEP"
            else -> "nopass"
        }
        val sb = StringBuilder("WIFI:")
        sb.append("T:").append(enc).append(';')
        sb.append("S:").append(escapeWifiField(ssid)).append(';')
        if (enc != "nopass" && !password.isNullOrEmpty()) {
            sb.append("P:").append(escapeWifiField(password)).append(';')
        }
        if (hidden) sb.append("H:true;")
        sb.append(';')
        return sb.toString()
    }

    private fun escapeVCardValue(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")

    /**
     * Build a vCard 3.0 payload for the contact QR type. The three
     * optional fields added in v1.0.28 (address / URL / note) use the
     * standard ADR, URL and NOTE properties; the whole address goes
     * in ADR's street slot, which is where this app's own parser
     * (ZXing) reads it back from. Blank values write no line, so a
     * card built without them is byte-identical to the old output.
     */
    fun buildVCard(
        name: String,
        phone: String?,
        email: String?,
        org: String?,
        address: String? = null,
        url: String? = null,
        note: String? = null,
        phone2: String? = null
    ): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\n")
        sb.append("VERSION:3.0\n")
        sb.append("FN:").append(escapeVCardValue(name)).append('\n')
        sb.append("N:").append(escapeVCardValue(name)).append(";;;;\n")
        if (!phone.isNullOrBlank()) sb.append("TEL;TYPE=CELL:").append(escapeVCardValue(phone)).append('\n')
        if (!phone2.isNullOrBlank()) sb.append("TEL;TYPE=WORK:").append(escapeVCardValue(phone2)).append('\n')
        if (!email.isNullOrBlank()) sb.append("EMAIL:").append(escapeVCardValue(email)).append('\n')
        if (!org.isNullOrBlank()) sb.append("ORG:").append(escapeVCardValue(org)).append('\n')
        if (!address.isNullOrBlank()) {
            sb.append("ADR:;;").append(escapeVCardValue(address)).append(";;;;\n")
        }
        if (!url.isNullOrBlank()) sb.append("URL:").append(escapeVCardValue(url)).append('\n')
        if (!note.isNullOrBlank()) sb.append("NOTE:").append(escapeVCardValue(note)).append('\n')
        sb.append("END:VCARD")
        return sb.toString()
    }

    /** Add https:// when the user typed a bare domain in the URL form. */
    fun normalizeUrlInput(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return trimmed
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    /** tel: payload for the phone create type. */
    fun buildTel(number: String): String = "tel:" + number.trim()

    /**
     * mailto: payload, with an optional subject and body
     * (percent-encoded, pure JVM). Subject comes first, body
     * second — the order this app's own mailto reader and
     * ZXing's both expect. With neither, the output is the bare
     * address, byte-identical to before the body existed.
     */
    fun buildMailto(address: String, subject: String?, body: String? = null): String {
        val base = "mailto:" + address.trim()
        val subj = subject?.trim().orEmpty()
        val text = body?.trim().orEmpty()
        val params = mutableListOf<String>()
        if (subj.isNotEmpty()) params.add("subject=" + percentEncode(subj))
        if (text.isNotEmpty()) params.add("body=" + percentEncode(text))
        return if (params.isEmpty()) base
        else base + "?" + params.joinToString("&")
    }

    private fun percentEncode(value: String): String {
        val sb = StringBuilder()
        for (byte in value.toByteArray(Charsets.UTF_8)) {
            // Judge the UNSIGNED byte value: converting a raw UTF-8
            // byte (>= 0x80) to a Char lands in the U+FFxx block,
            // where several values count as "letters" (halfwidth
            // katakana) and would leak into the payload unencoded.
            val b = byte.toInt() and 0xFF
            val c = b.toChar()
            if (b < 0x80 && (c.isLetterOrDigit() || c in "-._~")) {
                sb.append(c)
            } else {
                sb.append('%').append(String.format("%02X", b))
            }
        }
        return sb.toString()
    }

    /** SMSTO: payload understood by scanners (number + prefilled body). */
    fun buildSms(number: String, body: String?): String {
        val num = number.trim()
        val text = body?.trim().orEmpty()
        return if (text.isEmpty()) "SMSTO:$num" else "SMSTO:$num:$text"
    }

    /**
     * geo: payload for the location create type. An optional
     * place-name query rides as the standard `?q=` parameter
     * (percent-encoded); without one the output is unchanged.
     */
    fun buildGeo(latitude: Double, longitude: Double, query: String? = null): String {
        val base = "geo:$latitude,$longitude"
        val q = query?.trim().orEmpty()
        return if (q.isEmpty()) base else base + "?q=" + percentEncode(q)
    }

    private fun escapeVEventValue(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")

    /**
     * Build a VEVENT payload for the calendar-event create type.
     * Timestamps are written in UTC with the Z suffix so every
     * calendar app (and this app's own classifier) reads back the
     * exact same moment regardless of timezone. [endMs] null means
     * the form left it blank: the payload then ends one hour after
     * it begins (see EventTimeLogic.effectiveEnd).
     */
    fun buildCalendarEvent(
        title: String,
        beginMs: Long,
        endMs: Long?,
        location: String?,
        description: String?,
        allDay: Boolean = false
    ): String {
        val sb = StringBuilder()
        sb.append("BEGIN:VEVENT\n")
        sb.append("SUMMARY:").append(escapeVEventValue(title.trim())).append('\n')
        if (allDay) {
            // All-day shape: dates, not moments. DTEND is the
            // exclusive day after the last covered day (the
            // iCalendar convention, and how this app's own
            // CalendarInsertLogic reads it back). The last day
            // is the end's local calendar date, or the begin's
            // own date when the end is blank or not after it —
            // a single-day event either way.
            val lastDayMs = if (
                endMs != null &&
                EventTimeLogic.localDateOf(endMs) >
                EventTimeLogic.localDateOf(beginMs)
            ) {
                endMs
            } else {
                beginMs
            }
            sb.append("DTSTART;VALUE=DATE:")
                .append(EventTimeLogic.formatVEventDate(beginMs)).append('\n')
            sb.append("DTEND;VALUE=DATE:")
                .append(EventTimeLogic.formatVEventDatePlus(lastDayMs, 1))
                .append('\n')
        } else {
            sb.append("DTSTART:")
                .append(EventTimeLogic.formatVEventUtc(beginMs)).append('\n')
            sb.append("DTEND:")
                .append(
                    EventTimeLogic.formatVEventUtc(
                        EventTimeLogic.effectiveEnd(beginMs, endMs)
                    )
                )
                .append('\n')
        }
        if (!location.isNullOrBlank()) {
            sb.append("LOCATION:").append(escapeVEventValue(location.trim())).append('\n')
        }
        if (!description.isNullOrBlank()) {
            sb.append("DESCRIPTION:")
                .append(escapeVEventValue(description.trim())).append('\n')
        }
        sb.append("END:VEVENT")
        return sb.toString()
    }
}
