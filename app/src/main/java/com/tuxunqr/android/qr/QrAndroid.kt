package com.tuxunqr.android.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.camera.core.ImageProxy
import com.google.zxing.common.BitMatrix

/** Android-side bridges between camera/gallery frames and [QrCodec]. */
object QrAndroid {

    /**
     * Still-image cpp hits that need a second opinion before
     * they may reach a result page (v1.0.194): the GS1 DataBar
     * family only. Measured basis (desktop reader, same
     * zxing-cpp 3.0.2 core, 19-format request set): the five
     * synthetic texture images yield exactly two reader-level
     * false hits, both DataBar Stacked on the random-noise
     * texture — and no other format fakes anywhere in the
     * texture sets. The camera path is already covered by the
     * cross-frame confirmation gate (3 hits on cadence); the
     * still path has no such gate, and the Java chain cannot
     * re-read DataBar at all (its enum carries only the legacy
     * RSS_14 / RSS_EXPANDED names, never requested), so the
     * second opinion has to come from the cpp engine itself
     * on a resampled copy — see [verifyStillHit].
     *
     * The other sixteen formats stay unverified on the still
     * path exactly as before: zero observed fakes for them
     * across every texture set, and the .101 Java-chain
     * resample check already covers their Java-chain hits.
     * If a non-DataBar cpp fake is ever observed, extend
     * this set — the verifier itself is format-agnostic.
     */
    val STILL_VERIFY_CPP_FORMATS = setOf(
        "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
    )

    /** Whether a still-image cpp hit needs the second opinion. */
    fun needsStillVerify(format: String): Boolean =
        format in STILL_VERIFY_CPP_FORMATS

    /**
     * A re-decoded hit confirms the first one only when text
     * and format match exactly. A changed fake (the resample
     * usually turns a texture fake into a *different* fake
     * text) is a rejection, exactly like a vanished one.
     */
    fun confirmsStillHit(
        first: DecodedCode,
        again: DecodedCode?
    ): Boolean =
        again != null &&
            again.text == first.text &&
            again.format == first.format

    /**
     * Second opinion for a DataBar still hit: re-decode a 2x
     * bilinear-upscaled copy with the same cpp engine and
     * require the identical (text + format). Measured
     * operating point (same desktop core, 35 genuine DataBar
     * samples + the 2 texture fakes, grayscale-first
     * resampling as the app's pixel path does it): genuine
     * 35/35 survive, fakes 0/2 — both vanish at 2x. The
     * alternatives measured worse: 0.85x downscale kills
     * genuine dense DataBar (16/35) and a global-binarizer
     * re-decode lets both fakes through unchanged (2/2), so
     * neither is a verifier. Cost: one transient upscaled
     * bitmap (at most 3200 px on a side, the still path caps
     * sources at 1600) on the rare DataBar-hit path only;
     * any failure returns null and the caller falls through
     * to the rest of the chain instead of trusting the hit.
     */
    private fun verifyStillHit(
        bitmap: Bitmap,
        hit: DecodedCode
    ): DecodedCode? {
        if (!needsStillVerify(hit.format)) return hit
        return try {
            val scaled = Bitmap.createScaledBitmap(
                bitmap, bitmap.width * 2, bitmap.height * 2, true
            )
            val again = ZxingCppEngine.decodeBitmap(scaled)
            if (confirmsStillHit(hit, again)) hit else null
        } catch (e: Exception) {
            null
        }
    }

    fun matrixToBitmap(
        matrix: BitMatrix,
        foreground: Int = 0xFF000000.toInt(),
        background: Int = 0xFFFFFFFF.toInt()
    ): Bitmap {
        val pixels = QrCodec.matrixToPixels(matrix, foreground, background)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
        return bitmap
    }

    /**
     * Render a noise-code grid (v1.0.108) at [modulePx] pixels per
     * module with the standard 4-module quiet zone, in the given
     * foreground colour on white — the same geometry the sampler
     * expects to find again.
     */
    fun noiseToBitmap(
        grid: Array<BooleanArray>,
        modulePx: Int = 16,
        foreground: Int = 0xFF000000.toInt()
    ): Bitmap {
        val (gray, side) = NoiseCode.renderToPixels(grid, modulePx)
        val argb = IntArray(gray.size) { i ->
            if (gray[i] < 128) foreground else 0xFFFFFFFF.toInt()
        }
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(argb, 0, side, 0, 0, side, side)
        return bitmap
    }

    /**
     * Draw [icon] in the centre of a QR bitmap (used with higher error
     * correction so the covered modules still decode). A white rounded
     * pad sits behind the icon so it never touches the code directly.
     */
    fun drawCenterIcon(qr: Bitmap, icon: Bitmap): Bitmap {
        val result = qr.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val iconSize = (qr.width * 0.20f)
        val pad = iconSize * 0.14f
        val left = (qr.width - iconSize) / 2f
        val top = (qr.height - iconSize) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawRoundRect(
            left - pad, top - pad, left + iconSize + pad, top + iconSize + pad,
            pad, pad, paint
        )
        val scaled = Bitmap.createScaledBitmap(icon, iconSize.toInt(), iconSize.toInt(), true)
        canvas.drawBitmap(scaled, left, top, null)
        return result
    }

    /** Decode a gallery bitmap; downscales very large images first. */
    fun decodeBitmap(original: Bitmap): DecodedCode? {
        return try {
            val maxDim = 1600
            val scale = maxOf(original.width, original.height).toFloat() / maxDim
            val bitmap = if (scale > 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width / scale).toInt(),
                    (original.height / scale).toInt(),
                    true
                )
            } else {
                original
            }
            // Engine order for still images (v1.0.111): the
            // native zxing-cpp reader first, the Java ZXing
            // chain second, the noise sampler last. The pixel
            // copy only feeds the second and third engines, so
            // it is taken only when the native reader missed
            // (v1.0.147: one full-frame copy saved on every
            // native hit — the common case for still imports).
            // v1.0.167 adds the WeChat QRCode fallback between
            // the Java chain and the noise sampler: it reads QR
            // codes only, and only on a double miss.
            // v1.0.194: a DataBar cpp hit is not trusted
            // outright — it must survive the second opinion
            // first; an unverified one falls through to the
            // rest of the chain instead of reaching a page.
            ZxingCppEngine.decodeBitmap(bitmap)?.let { hit ->
                verifyStillHit(bitmap, hit)?.let { return it }
            }
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            QrCodec.decodeFromPixels(
                pixels, bitmap.width, bitmap.height
            ) ?: decodeWechat(pixels, bitmap.width, bitmap.height)
            ?: decodeNoise(pixels, bitmap.width, bitmap.height)
            ?: decodeTilesSingle(original)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Tile rescue for the single still decode (v1.0.149): the
     * downscaled chain above threw away every pixel past a
     * 1600 px longest side, which measuredly destroys a small
     * code sitting in a corner of a big photo. Only when the
     * whole chain missed, the source picture is cut into
     * [TileRescue] tiles and each tile is fed to the same two
     * engines at native resolution — native reader first, then
     * the Java chain (whose still-image 1D verification applies
     * per tile unchanged). First hit wins; its points are
     * offset back into source-picture coordinates. The noise
     * sampler never runs on tiles: cutting a noise code into
     * pieces cannot help it, and it already had its turn on the
     * whole picture above.
     */
    private fun decodeTilesSingle(original: Bitmap): DecodedCode? {
        if (!TileRescue.needed(original.width, original.height)) {
            return null
        }
        for (rect in TileRescue.rects(original.width, original.height)) {
            val tile = try {
                Bitmap.createBitmap(
                    original, rect.x, rect.y, rect.width, rect.height
                )
            } catch (e: Exception) {
                continue
            }
            val hit = ZxingCppEngine.decodeBitmap(tile)?.let { cppHit ->
                verifyStillHit(tile, cppHit)
            } ?: run {
                val pixels = IntArray(tile.width * tile.height)
                tile.getPixels(
                    pixels, 0, tile.width, 0, 0, tile.width, tile.height
                )
                QrCodec.decodeFromPixels(pixels, tile.width, tile.height)
            }
            if (hit != null) {
                return hit.copy(
                    points = hit.points.map { (x, y) ->
                        (x + rect.x) to (y + rect.y)
                    }
                )
            }
        }
        return null
    }

    /**
     * Tile supplement for the multi still decode (v1.0.149):
     * same rescue as [decodeTilesSingle], merged into [into]
     * behind everything the downscaled pass already found.
     * Only codes the downscaled pass missed are added
     * (deduplicated by text + format, tile order); their points
     * are mapped into the displayed downscale's coordinates via
     * [TileRescue.mapPoint], with a mapped tile-centre point
     * synthesised when a decoder reported no points, so the
     * picker's marker lands in the right tile instead of the
     * frame-centre fallback.
     */
    private fun decodeTilesMulti(
        original: Bitmap,
        display: Bitmap,
        into: LinkedHashMap<Pair<String, String>, DecodedCode>
    ) {
        if (!TileRescue.needed(original.width, original.height)) return
        for (rect in TileRescue.rects(original.width, original.height)) {
            val tile = try {
                Bitmap.createBitmap(
                    original, rect.x, rect.y, rect.width, rect.height
                )
            } catch (e: Exception) {
                continue
            }
            val found = LinkedHashMap<Pair<String, String>, DecodedCode>()
            for (code in ZxingCppEngine.decodeBitmapMulti(tile)) {
                // v1.0.194: same second opinion as the
                // downscaled pass — unverified DataBar entries
                // are dropped before they can merge in.
                val verified = verifyStillHit(tile, code) ?: continue
                found[verified.text to verified.format] = verified
            }
            val pixels = IntArray(tile.width * tile.height)
            tile.getPixels(
                pixels, 0, tile.width, 0, 0, tile.width, tile.height
            )
            for (code in QrCodec.decodeMultipleFromPixels(
                pixels, tile.width, tile.height
            )) {
                val key = code.text to code.format
                if (key !in found) found[key] = code
            }
            for ((key, code) in found) {
                if (key in into) continue
                val mapped = if (code.points.isNotEmpty()) {
                    code.points.map { (x, y) ->
                        TileRescue.mapPoint(
                            x, y, rect,
                            original.width, original.height,
                            display.width, display.height
                        )
                    }
                } else {
                    listOf(
                        TileRescue.mapPoint(
                            rect.width / 2f, rect.height / 2f, rect,
                            original.width, original.height,
                            display.width, display.height
                        )
                    )
                }
                into[key] = code.copy(points = mapped)
            }
        }
    }

    /**
     * The result of a multi-code still decode (v1.0.143): the
     * bitmap the decode actually ran on (downscaled to at most
     * 1600 px on a side, exactly like [decodeBitmap]) and every
     * code found in it, positions in that bitmap's coordinates.
     */
    class MultiDecode(
        val bitmap: Bitmap,
        val codes: List<DecodedCode>
    )

    /**
     * Decode every code in a gallery bitmap (v1.0.143), for the
     * import multi-code picker. Engine order mirrors
     * [decodeBitmap]: the native multi reader first, the Java
     * multi pass merged in behind it (deduplicated by
     * text + format, native order first), and the noise sampler
     * only when no standard code was found at all — the same
     * rule the single path keeps, so a picture holding both a
     * standard code and a noise code offers the standard ones;
     * the noise code still needs a picture of its own.
     */
    fun decodeBitmapMulti(original: Bitmap): MultiDecode? {
        return try {
            val maxDim = 1600
            val scale = maxOf(original.width, original.height).toFloat() / maxDim
            val bitmap = if (scale > 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width / scale).toInt(),
                    (original.height / scale).toInt(),
                    true
                )
            } else {
                original
            }
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            val merged = LinkedHashMap<Pair<String, String>, DecodedCode>()
            for (code in ZxingCppEngine.decodeBitmapMulti(bitmap)) {
                // v1.0.194: an unverified DataBar entry never
                // reaches the picker — the Java multi pass below
                // cannot read DataBar, so a dropped entry is
                // simply dropped, never replaced by a fake.
                val verified = verifyStillHit(bitmap, code) ?: continue
                merged[verified.text to verified.format] = verified
            }
            for (code in QrCodec.decodeMultipleFromPixels(
                pixels, bitmap.width, bitmap.height
            )) {
                val key = code.text to code.format
                if (key !in merged) merged[key] = code
            }
            // Tile supplement (v1.0.149): small codes the
            // downscale destroyed are looked for at native
            // resolution in the source picture and merged in
            // behind the downscaled pass's finds. Runs even
            // when the downscaled pass found nothing (a picture
            // of only small codes still deserves the picker);
            // the noise fallback below still only fires when
            // no standard code exists anywhere, tiles included
            // — the same rule the downscaled pass always kept.
            decodeTilesMulti(original, bitmap, merged)
            val codes = if (merged.isNotEmpty()) {
                merged.values.toList()
            } else {
                listOfNotNull(
                    decodeNoise(pixels, bitmap.width, bitmap.height)
                )
            }
            MultiDecode(bitmap, codes)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The camera-side noise attempt (v1.0.109): centre square of
     * a Y plane, downscaled to at most 720 px on the side, fed to
     * the same sampler as still images. The returned code carries
     * the centre square's corners as its points, so the freeze
     * marker lands mid-code (the square is centred, so its centre
     * is the frame centre at any rotation). Null on any failure —
     * the analyzer treats it as just another empty frame.
     */
    fun noiseFromYPlane(
        bytes: ByteArray,
        width: Int,
        height: Int
    ): DecodedCode? {
        return try {
            val side = minOf(width, height)
            if (side < 100) return null
            val xOff = (width - side) / 2
            val yOff = (height - side) / 2
            var step = 1
            while (side / step > 720) step++
            val outSide = side / step
            val gray = IntArray(outSide * outSide)
            for (y in 0 until outSide) {
                for (x in 0 until outSide) {
                    gray[y * outSide + x] =
                        bytes[(yOff + y * step) * width +
                            (xOff + x * step)].toInt() and 0xFF
                }
            }
            val decoded = NoiseCode.decodeFromPixels(
                gray, outSide, outSide
            ) ?: return null
            val cx = width / 2f
            val cy = height / 2f
            val half = side / 2f
            val points = listOf(
                (cx - half) to (cy - half),
                (cx + half) to (cy - half),
                (cx - half) to (cy + half),
                (cx + half) to (cy + half)
            )
            DecodedCode(
                decoded.toText(), NoiseCode.FORMAT_NAME,
                points = points
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The WeChat QRCode fallback for still images (v1.0.167):
     * runs only after zxing-cpp and the Java chain both missed,
     * on the same pixels converted to luminance (the same
     * formula [decodeNoise] uses). QR codes only — a miss here
     * costs one pass and the chain moves on to the noise
     * sampler exactly as before.
     */
    private fun decodeWechat(
        argb: IntArray,
        width: Int,
        height: Int
    ): DecodedCode? {
        val gray = ByteArray(argb.size)
        for (i in argb.indices) {
            val c = argb[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            gray[i] = ((r * 299 + g * 587 + b * 114) / 1000).toByte()
        }
        return WeChatQrEngine.decodeGray(gray, width, height)
    }

    /**
     * The camera-side WeChat pass (v1.0.167): the Y plane is
     * already grayscale, so it goes to the engine as-is. Runs
     * on the scan page's cadence frames only, after zxing-cpp
     * and the Java chain both missed the frame; a hit carries
     * the engine's corner points in frame coordinates and
     * enters the same confirmation tracker as any other hit.
     * Null on any failure — the analyzer treats it as just
     * another empty frame.
     */
    fun wechatFromYPlane(
        bytes: ByteArray,
        width: Int,
        height: Int
    ): DecodedCode? {
        return try {
            WeChatQrEngine.decodeGray(bytes, width, height)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * The noise-code fallback for still images (v1.0.108): runs
     * only after the whole ZXing chain found nothing, on the same
     * pixels, converted to luminance. A hit becomes a DecodedCode
     * in the NOISE format whose text is the payload's meaning —
     * the envelope text for encrypted payloads (the result page's
     * unlock flow takes it from there), the plaintext otherwise.
     */
    private fun decodeNoise(
        argb: IntArray,
        width: Int,
        height: Int
    ): DecodedCode? {
        val gray = IntArray(argb.size)
        for (i in argb.indices) {
            val c = argb[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            gray[i] = (r * 299 + g * 587 + b * 114) / 1000
        }
        val decoded = NoiseCode.decodeFromPixels(gray, width, height)
            ?: return null
        return DecodedCode(decoded.toText(), NoiseCode.FORMAT_NAME)
    }

    /**
     * Decode one camera analysis frame (YUV_420_888).
     *
     * Crash-safety contract: this runs on the camera analyzer thread,
     * where an escaping exception kills the process. The whole body is
     * guarded; any failure (odd buffer geometry, a decoder edge case)
     * simply means "nothing decoded in this frame" and returns null.
     *
     * Attempts follow [DecodePlan]: most frames only try the plain
     * orientation (2D symbologies do not care about rotation), every
     * fourth frame also tries the rotated orientations for sideways
     * 1D barcodes and a centre-crop pass for distant small codes,
     * and the inverted pass runs when [tryInverted] is on so
     * white-on-black codes read. [onLuminance], when given,
     * receives the frame's average luminance for the low-light hint.
     */
    fun decodeImageProxy(
        image: ImageProxy,
        tryInverted: Boolean = true,
        frameIndex: Long = 0L,
        onLuminance: ((Int) -> Unit)? = null
    ): DecodedCode? {
        return try {
            decodeFrame(image, tryInverted, frameIndex, onLuminance, retainFrame = false)?.code
        } catch (e: Exception) {
            null
        }
    }

    /**
     * One analysed camera frame and what the decoder found in
     * it (v1.0.102): the tight Y plane the decode actually read
     * — the freeze-frame confirmation displays THIS frame's
     * image, never a neighbour — plus the display rotation the
     * plane needs to appear upright.
     *
     * Ownership of [yPlane] (v1.0.117): when [code] is non-null,
     * or when the caller asked to retain the frame, the array is
     * this capture's own copy and stays valid forever. On a miss
     * the caller did not ask to retain, the array is the shared
     * decode scratch: valid only until the next decode call and
     * strictly for synchronous use — retaining it is a bug.
     */
    class FrameCapture(
        val code: DecodedCode?,
        val yPlane: ByteArray,
        val width: Int,
        val height: Int,
        val rotationDegrees: Int
    )

    /** [decodeImageProxy] that also hands back the frame itself.
     *  [retainFrame] asks for a private copy of a miss frame's
     *  plane (the scan page's noise-cadence frames); hit frames
     *  always carry their own copy regardless. */
    fun decodeImageProxyWithFrame(
        image: ImageProxy,
        tryInverted: Boolean = true,
        frameIndex: Long = 0L,
        onLuminance: ((Int) -> Unit)? = null,
        retainFrame: Boolean = true
    ): FrameCapture? {
        return try {
            decodeFrame(image, tryInverted, frameIndex, onLuminance, retainFrame)
        } catch (e: Exception) {
            null
        }
    }

    /** Render a tightly packed Y plane as a grayscale bitmap. */
    fun yPlaneToBitmap(bytes: ByteArray, width: Int, height: Int): Bitmap {
        val pixels = IntArray(width * height)
        for (i in pixels.indices) {
            val v = bytes[i].toInt() and 0xFF
            pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    // Decode scratch (v1.0.117): an analysed frame used to
    // allocate a fresh width*height array (921,600 bytes at
    // 720p) plus a row buffer, on every frame, in a stream where
    // almost every frame is a miss whose array is dropped at
    // once. The copy now lands in one reusable scratch; only a
    // hit frame (the one the freeze confirmation displays) or a
    // frame the caller explicitly retains pays for a private
    // copy. All of decodeFrame holds frameLock, so two callers
    // can never interleave on the scratch — the camera analyzer
    // is serial anyway; the lock is cheap insurance.
    private val frameLock = Any()
    private var scratchBytes: ByteArray? = null
    private var scratchRow: ByteArray? = null

    private fun decodeFrame(
        image: ImageProxy,
        tryInverted: Boolean,
        frameIndex: Long,
        onLuminance: ((Int) -> Unit)?,
        retainFrame: Boolean
    ): FrameCapture? = synchronized(frameLock) {
        val plane = image.planes.firstOrNull() ?: return null
        val width = image.width
        val height = image.height
        if (width <= 0 || height <= 0) return null
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        if (rowStride <= 0 || pixelStride <= 0) return null

        // Copy the Y plane into a tight width*height array. The buffer
        // is duplicated and every read is bounds-checked: some devices
        // hand out buffers shorter than rowStride * height (the last
        // row's padding is trimmed), and position()/get() past the
        // limit throws — that was the v1.0.0 open-camera crash.
        val buffer = plane.buffer.duplicate()
        val bytes = scratchBytes?.takeIf { it.size == width * height }
            ?: ByteArray(width * height).also { scratchBytes = it }
        if (pixelStride == 1) {
            val row = scratchRow?.takeIf { it.size >= rowStride }
                ?: ByteArray(rowStride).also { scratchRow = it }
            for (y in 0 until height) {
                val pos = y * rowStride
                if (pos >= buffer.limit()) break
                buffer.position(pos)
                val toRead = minOf(rowStride, buffer.remaining())
                if (toRead <= 0) break
                buffer.get(row, 0, toRead)
                System.arraycopy(row, 0, bytes, y * width, minOf(width, toRead))
            }
        } else {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val pos = y * rowStride + x * pixelStride
                    if (pos >= buffer.limit()) return null
                    bytes[y * width + x] = buffer.get(pos)
                }
            }
        }

        if (onLuminance != null) {
            try {
                onLuminance(averageLuminance(bytes))
            } catch (e: Exception) {
                // luminance reporting is best-effort only
            }
        }

        // Engine order for camera frames (v1.0.111): zxing-cpp
        // first (it searches rotation/inversion/downscale
        // internally, every frame); on a miss the Java chain
        // runs its attempt plan unchanged — QrCodec
        // .decodeFromYPlane (v1.0.87), pure JVM, so the drill
        // tests exercise the exact fallback production code.
        val code = ZxingCppEngine.decodeYPlane(bytes, width, height)
            ?: QrCodec.decodeFromYPlane(
                bytes, width, height, tryInverted, frameIndex
            )
        val rotation = try {
            image.imageInfo.rotationDegrees
        } catch (e: Exception) {
            0
        }
        // A hit frame is displayed by the freeze confirmation and
        // must own its pixels; a retained miss frame likewise.
        // Any other miss hands out the scratch itself — the one
        // consumer reads it synchronously before the next frame.
        val captureBytes =
            if (code != null || retainFrame) bytes.copyOf() else bytes
        return FrameCapture(code, captureBytes, width, height, rotation)
    }
}
