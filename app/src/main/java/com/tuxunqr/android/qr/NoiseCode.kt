package com.tuxunqr.android.qr

import com.google.zxing.common.reedsolomon.GenericGF
import com.google.zxing.common.reedsolomon.ReedSolomonDecoder
import com.google.zxing.common.reedsolomon.ReedSolomonEncoder
import java.util.zip.CRC32

/**
 * The noise code (v1.0.108): a square of black/white modules with
 * no finder patterns — to any other scanner it is just noise.
 * The full spec lives in docs/NOISE_CODE_FORMAT.md; in short:
 *
 *  - Row 0 is a sync row: alternating modules, black first. It
 *    fixes the module pitch and gives sampling a strong signature.
 *  - Row 1 starts with a 4-module orientation marker (1,1,1,0).
 *  - The remaining cells carry, MSB first: a frame
 *    (magic "TN" ‖ version ‖ flags ‖ length ‖ payload ‖ CRC-32)
 *    protected by Reed-Solomon parity (25% of the stream, ZXing's
 *    GF(256) implementation — the same code QR relies on).
 *  - Cells past the stream are filled with pseudo-random modules
 *    seeded by the frame's CRC, so the whole square reads as
 *    noise and the fill needs no signalling.
 *
 * The payload is either a [SecretEnvelope] binary (flags bit 0 —
 * real encryption, password required) or raw UTF-8 (no password:
 * camouflage only, and the UI says exactly that).
 *
 * Decoding samples a grayscale image over a bounded candidate
 * space (4 rotations × grid sizes × box scales × quiet-zone
 * widths) and lets the chain RS → magic → CRC (→ GCM at the
 * envelope layer) reject everything that is not a real code:
 * a false accept needs all of them to pass by chance.
 */
object NoiseCode {

    /** Grid sizes in modules per side (sync row included), odd. */
    val GRID_SIZES = listOf(25, 33, 41, 49, 57)

    const val FORMAT_NAME = "NOISE"

    private const val MAGIC_T: Byte = 0x54 // 'T'
    private const val MAGIC_N: Byte = 0x4E // 'N'
    private const val VERSION: Byte = 1
    private const val FLAG_ENCRYPTED = 0x01
    private const val FRAME_OVERHEAD = 2 + 1 + 1 + 2 + 4
    private const val MARKER_CELLS = 4

    class Decoded(
        val payload: ByteArray,
        val encrypted: Boolean,
        val gridSize: Int
    ) {
        /** The DecodedCode text this payload means: the envelope
         *  text for encrypted payloads (the unlock page takes it
         *  from there), the plaintext itself otherwise. */
        fun toText(): String = if (encrypted) {
            SecretEnvelope.bytesToText(payload)
        } else {
            String(payload, Charsets.UTF_8)
        }
    }

    // ---- capacities -------------------------------------------------

    private fun dataCells(n: Int): Int = n * (n - 1) - MARKER_CELLS

    private fun totalBytes(n: Int): Int = dataCells(n) / 8

    private fun parityBytes(n: Int): Int = totalBytes(n) / 4

    /** Payload bytes a grid of [n] modules can carry. */
    fun maxPayload(n: Int): Int =
        totalBytes(n) - parityBytes(n) - FRAME_OVERHEAD

    /** Smallest grid that fits [payloadBytes], or null. */
    fun gridSizeFor(payloadBytes: Int): Int? =
        GRID_SIZES.firstOrNull { payloadBytes <= maxPayload(it) }

    fun fits(payloadBytes: Int): Boolean = gridSizeFor(payloadBytes) != null

    /**
     * The (payload bytes, encrypted) a stored code text stands
     * for — used when re-rendering a noise code from its history
     * text. A text that parses as an envelope is the encrypted
     * form; anything else is the plain form's own text.
     */
    fun payloadBytesFor(text: String): Pair<ByteArray, Boolean>? {
        val env = SecretEnvelope.textToBytes(text)
        if (env != null) return env to true
        val raw = text.toByteArray(Charsets.UTF_8)
        return if (fits(raw.size)) raw to false else null
    }

    // ---- frame --------------------------------------------------------

    private fun buildFrame(payload: ByteArray, encrypted: Boolean): ByteArray {
        val frame = ByteArray(FRAME_OVERHEAD + payload.size)
        frame[0] = MAGIC_T
        frame[1] = MAGIC_N
        frame[2] = VERSION
        frame[3] = (if (encrypted) FLAG_ENCRYPTED else 0).toByte()
        frame[4] = (payload.size shr 8).toByte()
        frame[5] = payload.size.toByte()
        payload.copyInto(frame, 6)
        val crc = CRC32()
        crc.update(frame, 0, 6 + payload.size)
        val v = crc.value
        val at = 6 + payload.size
        frame[at] = (v shr 24).toByte()
        frame[at + 1] = (v shr 16).toByte()
        frame[at + 2] = (v shr 8).toByte()
        frame[at + 3] = v.toByte()
        return frame
    }

    private fun parseFrame(data: ByteArray): Pair<ByteArray, Boolean>? {
        if (data.size < FRAME_OVERHEAD) return null
        if (data[0] != MAGIC_T || data[1] != MAGIC_N ||
            data[2] != VERSION
        ) {
            return null
        }
        val len = ((data[4].toInt() and 0xFF) shl 8) or
            (data[5].toInt() and 0xFF)
        if (6 + len + 4 > data.size) return null
        val crc = CRC32()
        crc.update(data, 0, 6 + len)
        val at = 6 + len
        val stored = ((data[at].toLong() and 0xFF) shl 24) or
            ((data[at + 1].toLong() and 0xFF) shl 16) or
            ((data[at + 2].toLong() and 0xFF) shl 8) or
            (data[at + 3].toLong() and 0xFF)
        if (crc.value != stored) return null
        val encrypted = data[3].toInt() and FLAG_ENCRYPTED != 0
        return data.copyOfRange(6, 6 + len) to encrypted
    }

    // ---- Reed-Solomon (ZXing's GF(256), fresh codec per call
    // ---- so concurrent encode/decode never share state) --------------

    private fun rsEncode(data: ByteArray, parity: Int): ByteArray {
        val ints = IntArray(data.size + parity)
        for (i in data.indices) ints[i] = data[i].toInt() and 0xFF
        ReedSolomonEncoder(GenericGF.QR_CODE_FIELD_256)
            .encode(ints, parity)
        return ByteArray(ints.size) { ints[it].toByte() }
    }

    private fun rsDecode(stream: ByteArray, parity: Int): ByteArray? {
        val ints = IntArray(stream.size) { stream[it].toInt() and 0xFF }
        return try {
            ReedSolomonDecoder(GenericGF.QR_CODE_FIELD_256)
                .decode(ints, parity)
            ByteArray(stream.size - parity) { ints[it].toByte() }
        } catch (e: Exception) {
            null
        }
    }

    // ---- encode -------------------------------------------------------

    /**
     * The module grid for [payload] (true = black), sync row
     * included; null when the payload fits no grid. Deterministic:
     * the same payload always renders the same code.
     */
    fun encode(payload: ByteArray, encrypted: Boolean): Array<BooleanArray>? {
        val n = gridSizeFor(payload.size) ?: return null
        val frame = buildFrame(payload, encrypted)
        val total = totalBytes(n)
        val parity = parityBytes(n)
        val data = ByteArray(total - parity)
        frame.copyInto(data)
        val stream = rsEncode(data, parity)
        val grid = Array(n) { BooleanArray(n) }
        for (c in 0 until n) grid[0][c] = c % 2 == 0
        grid[1][0] = true
        grid[1][1] = true
        grid[1][2] = true
        grid[1][3] = false
        val totalBits = total * 8
        var idx = 0
        // Noise fill seeded by the frame CRC (its last 4 bytes).
        var lcg = ((frame[frame.size - 4].toLong() and 0xFF) shl 24) or
            ((frame[frame.size - 3].toLong() and 0xFF) shl 16) or
            ((frame[frame.size - 2].toLong() and 0xFF) shl 8) or
            (frame[frame.size - 1].toLong() and 0xFF)
        for (r in 1 until n) {
            for (c in 0 until n) {
                if (r == 1 && c < MARKER_CELLS) continue
                val bit = if (idx < totalBits) {
                    val b = stream[idx / 8].toInt()
                    (b shr (7 - idx % 8)) and 1 == 1
                } else {
                    lcg = lcg * 6364136223846793005L + 1442695040888963407L
                    (lcg ushr 63) == 1L
                }
                grid[r][c] = bit
                idx++
            }
        }
        return grid
    }

    // ---- rendering for tests and image export -------------------------

    /**
     * Render a grid to grayscale pixels (0 black, 255 white) with
     * a white quiet zone; returns the pixels and the side length.
     */
    fun renderToPixels(
        grid: Array<BooleanArray>,
        modulePx: Int = 12,
        quietModules: Int = 4
    ): Pair<IntArray, Int> {
        val n = grid.size
        val side = (n + quietModules * 2) * modulePx
        val px = IntArray(side * side) { 255 }
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (!grid[r][c]) continue
                val y0 = (r + quietModules) * modulePx
                val x0 = (c + quietModules) * modulePx
                for (y in y0 until y0 + modulePx) {
                    for (x in x0 until x0 + modulePx) {
                        px[y * side + x] = 0
                    }
                }
            }
        }
        return px to side
    }

    // ---- decode ---------------------------------------------------------

    /**
     * Find and decode a noise code in a grayscale image
     * (0..255 per pixel, row-major). The code is expected to sit
     * roughly centred and upright-ish; the candidate search and
     * the validation chain do the rest. Null when no candidate
     * validates — random photos land here, by design.
     */
    fun decodeFromPixels(
        pixels: IntArray,
        width: Int,
        height: Int
    ): Decoded? {
        var src = pixels
        var w = width
        var h = height
        for (rotation in 0..3) {
            if (rotation > 0) {
                val rotated = rotate90(src, w, h)
                src = rotated.first
                w = rotated.second
                h = rotated.third
            }
            for (n in GRID_SIZES) {
                for (boxFrac in BOX_FRACTIONS) {
                    for (quiet in QUIET_VARIANTS) {
                        val hit = trySample(src, w, h, n, boxFrac, quiet)
                        if (hit != null) return hit
                    }
                }
            }
        }
        return null
    }

    private val BOX_FRACTIONS =
        listOf(1.0, 0.96, 0.92, 0.88, 0.84, 0.80)
    private val QUIET_VARIANTS = listOf(4, 2, 0)

    private fun rotate90(
        px: IntArray,
        w: Int,
        h: Int
    ): Triple<IntArray, Int, Int> {
        val out = IntArray(px.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                out[x * h + (h - 1 - y)] = px[y * w + x]
            }
        }
        return Triple(out, h, w)
    }

    private fun trySample(
        px: IntArray,
        w: Int,
        h: Int,
        n: Int,
        boxFrac: Double,
        quiet: Int
    ): Decoded? {
        val side = minOf(w, h) * boxFrac
        if (side < n * 2) return null
        val x0 = (w - side) / 2.0
        val y0 = (h - side) / 2.0
        val span = n + quiet * 2
        val cell = side / span
        // Cell-centre luminance, majority of a 3x3 mini-sample so
        // a module still reads right with slight misalignment.
        fun lumAt(r: Int, c: Int): Int {
            val cx = x0 + (c + quiet + 0.5) * cell
            val cy = y0 + (r + quiet + 0.5) * cell
            var sum = 0
            var count = 0
            val step = cell / 4.0
            for (dy in -1..1) {
                for (dx in -1..1) {
                    val sx = (cx + dx * step).toInt().coerceIn(0, w - 1)
                    val sy = (cy + dy * step).toInt().coerceIn(0, h - 1)
                    sum += px[sy * w + sx]
                    count++
                }
            }
            return sum / count
        }
        // Adaptive threshold from the sync row's own extremes.
        val row0 = IntArray(n) { lumAt(0, it) }
        val lo = row0.min()
        val hi = row0.max()
        if (hi - lo < 40) return null
        val threshold = (lo + hi) / 2
        fun bit(r: Int, c: Int): Boolean =
            (if (r == 0) row0[c] else lumAt(r, c)) < threshold
        // Sync row: alternating, black first; a couple of damaged
        // modules are tolerated, a photo texture is not.
        var mismatches = 0
        for (c in 0 until n) {
            if (bit(0, c) != (c % 2 == 0)) mismatches++
        }
        if (mismatches > maxOf(1, n / 12)) return null
        // Orientation marker must read exactly.
        if (!bit(1, 0) || !bit(1, 1) || !bit(1, 2) || bit(1, 3)) {
            return null
        }
        val total = totalBytes(n)
        val stream = ByteArray(total)
        var idx = 0
        val totalBits = total * 8
        for (r in 1 until n) {
            for (c in 0 until n) {
                if (r == 1 && c < MARKER_CELLS) continue
                if (idx >= totalBits) break
                if (bit(r, c)) {
                    stream[idx / 8] = (stream[idx / 8].toInt() or
                        (1 shl (7 - idx % 8))).toByte()
                }
                idx++
            }
        }
        val data = rsDecode(stream, parityBytes(n)) ?: return null
        val (payload, encrypted) = parseFrame(data) ?: return null
        return Decoded(payload, encrypted, n)
    }
}
