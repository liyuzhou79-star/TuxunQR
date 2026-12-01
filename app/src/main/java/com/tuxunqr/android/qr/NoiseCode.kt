package com.tuxunqr.android.qr

import com.google.zxing.common.reedsolomon.GenericGF
import com.google.zxing.common.reedsolomon.ReedSolomonDecoder
import com.google.zxing.common.reedsolomon.ReedSolomonEncoder
import java.util.zip.CRC32
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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
        // Fill the data area past the frame with the frame-CRC
        // seeded noise before the parity is computed (the format
        // doc always said the whole square reads as noise; until
        // v1.0.129 this area stayed 0x00, which rendered as a big
        // white hole in the middle of short-payload codes). The
        // fill is inside the RS-protected area but outside the
        // frame: decoders read only the frame and check its CRC,
        // so old decoders read new codes and new decoders read
        // old (zero-filled) ones.
        var fillLcg = crcSeed(frame)
        for (i in frame.size until data.size) {
            fillLcg = fillLcg * 6364136223846793005L +
                1442695040888963407L
            data[i] = (fillLcg ushr 56).toByte()
        }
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
        var lcg = crcSeed(frame)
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

    /** The LCG seed both noise fills start from: the frame's
     *  CRC-32 (its last 4 bytes, big-endian). */
    private fun crcSeed(frame: ByteArray): Long =
        ((frame[frame.size - 4].toLong() and 0xFF) shl 24) or
            ((frame[frame.size - 3].toLong() and 0xFF) shl 16) or
            ((frame[frame.size - 2].toLong() and 0xFF) shl 8) or
            (frame[frame.size - 1].toLong() and 0xFF)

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
        decodeAttempts(pixels, width, height)?.let { return it }
        // Stage C (v1.0.129): aspect rescue. Saves written before
        // that version squeezed square codes to an 8:3 rectangle
        // (the save-size logic used the barcode ratio for every
        // non-QR format), which no square sampler can read. When
        // a picture is at least twice as wide as tall (or the
        // reverse) and the plain attempts missed, stretch the
        // short side back out to a square and run the whole chain
        // once more. The gate keeps ordinary wide photos (16:9 is
        // 1.78) out of the extra pass.
        if (!aspectRescueApplies(width, height)) return null
        val side = maxOf(width, height)
        val squared = stretchToSquare(pixels, width, height, side)
        return decodeAttempts(squared, side, side)
    }

    /**
     * Whether stage C applies: the shorter side at least 60 px
     * (below that there is nothing to recover) and the aspect
     * ratio at least 2:1.
     */
    fun aspectRescueApplies(width: Int, height: Int): Boolean {
        val lo = minOf(width, height)
        val hi = maxOf(width, height)
        return lo >= 60 && hi >= lo * 2
    }

    /** Nearest-neighbour resample of a [w]×[h] image to a
     *  [side]×[side] square (each axis scaled independently, so a
     *  squeezed axis is stretched back out). */
    private fun stretchToSquare(
        px: IntArray,
        w: Int,
        h: Int,
        side: Int
    ): IntArray {
        val out = IntArray(side * side)
        for (y in 0 until side) {
            val sy = ((y + 0.5) * h / side).toInt().coerceIn(0, h - 1)
            for (x in 0 until side) {
                val sx = ((x + 0.5) * w / side).toInt()
                    .coerceIn(0, w - 1)
                out[y * side + x] = px[sy * w + sx]
            }
        }
        return out
    }

    private fun decodeAttempts(
        pixels: IntArray,
        width: Int,
        height: Int
    ): Decoded? {
        var src = pixels
        var w = width
        var h = height
        val locateDeadline = System.nanoTime() +
            LOCATE_BUDGET_MS * 1_000_000L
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
            // Stage B (v1.0.120): the centred-box search above
            // assumes the code fills most of the frame and sits
            // axis-aligned. When it misses, locate the sync row
            // directly in the image and sample on an affine grid
            // fitted to it — this is what lifts the occupancy
            // floor and the shear tolerance. Same validation
            // chain, so a false accept still needs RS + magic +
            // CRC ( + GCM) to pass by chance. The stage is
            // time-boxed across all rotations: on texture-heavy
            // non-code photos the locator may find many plausible
            // sync rows, and a fallback must never hang an import.
            // Candidates come normal-first, anisotropic last
            // (v1.0.137): a vertically squeezed code's sync band
            // is far thinner than its horizontal pitch implies,
            // and only the anisotropic candidates can anchor it —
            // this is what lets the camera read a squeezed old
            // save shown on paper or another screen, where the
            // whole-frame aspect rescue (stage C) cannot fire
            // because the camera crop is square.
            tryLocate(src, w, h, locateDeadline)?.let { return it }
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

    // ---- stage B: sync-row location + affine sampling (v1.0.120) ----

    /** Working-side cap for the location stage: it scans every
     *  row, and a multi-megapixel import must not stall on what
     *  is only a fallback. Codes worth finding have modules far
     *  above the floor even after this downscale. */
    private const val LOCATE_MAX_SIDE = 1600
    private const val MAX_SYNC_CANDIDATES = 16
    /** Cap on anisotropic (vertically squeezed) candidates per
     *  locate pass (v1.0.137); they are tried after all normal
     *  candidates and share the same time budget. */
    private const val MAX_ANISO_CANDIDATES = 8
    /** Band height / horizontal run median at or above which a
     *  sync band counts as a normal (isotropic) code. */
    private const val ANISO_NORMAL_MIN = 0.45f
    /** Thinnest band still admitted as an anisotropic candidate:
     *  a 4:1 vertical squeeze leaves a band of 0.25× the
     *  horizontal median; 0.24 keeps a hair of margin. */
    private const val ANISO_MIN_BAND_RATIO = 0.24f
    /** Total time stage B may spend across all rotations of one
     *  decode call before it gives up and returns null. */
    private const val LOCATE_BUDGET_MS = 2500L

    private class SyncCandidate(
        val n: Int,
        /** Module boundary x positions (n+1 of them) measured on
         *  the sync band's centre row. */
        val boundaries: FloatArray,
        /** Centre row of the sync band. */
        val centreY: Float,
        /** Sync band height in px (≈ the vertical module pitch). */
        val bandHeight: Float,
        /** True when the band is much thinner than the horizontal
         *  pitch implies — a code squeezed vertically (v1.0.137:
         *  pre-v1.0.129 saves at 8:3, seen by the camera on paper
         *  or another screen). Such candidates are only tried
         *  after every normal one: the thinner gate also matches
         *  more photo textures, and the normal path's cost and
         *  behaviour must stay exactly as measured before. */
        val anisotropic: Boolean = false
    )

    private fun tryLocate(
        pixels: IntArray,
        width: Int,
        height: Int,
        deadline: Long
    ): Decoded? {
        var px = pixels
        var w = width
        var h = height
        var step = 1
        while (maxOf(w, h) / step > LOCATE_MAX_SIDE) step++
        if (step > 1) {
            val nw = w / step
            val nh = h / step
            val small = IntArray(nw * nh)
            for (y in 0 until nh) {
                for (x in 0 until nw) {
                    small[y * nw + x] = px[(y * step) * w + x * step]
                }
            }
            px = small
            w = nw
            h = nh
        }
        val threshold = otsuThreshold(px)
        val bin = BooleanArray(px.size) { px[it] < threshold }
        for (cand in findSyncCandidates(bin, w, h, deadline)) {
            if (System.nanoTime() > deadline) return null
            val hit = tryAffine(px, w, h, cand, deadline)
            if (hit != null) return hit
        }
        return null
    }

    private fun otsuThreshold(px: IntArray): Int {
        val hist = IntArray(256)
        for (v in px) hist[v and 0xFF]++
        var sumAll = 0L
        for (i in 0..255) sumAll += i.toLong() * hist[i]
        var sumB = 0L
        var countB = 0
        var best = -1.0
        var threshold = 127
        for (i in 0..255) {
            countB += hist[i]
            if (countB == 0) continue
            val countF = px.size - countB
            if (countF == 0) break
            sumB += i.toLong() * hist[i]
            val meanB = sumB.toDouble() / countB
            val meanF = (sumAll - sumB).toDouble() / countF
            val between = countB.toDouble() * countF *
                (meanB - meanF) * (meanB - meanF)
            if (between > best) {
                best = between
                // The split point itself is a poor threshold on
                // cleanly bimodal images (every split between the
                // two spikes scores the same, and the first one
                // wins at the dark spike's own value); the class
                // means' midpoint separates the spikes properly.
                threshold = ((meanB + meanF) / 2).toInt()
            }
        }
        return threshold
    }

    private class RowRuns(
        val starts: IntArray,
        val lens: IntArray,
        val blacks: BooleanArray,
        val count: Int
    )

    private fun runsOf(bin: BooleanArray, w: Int, y: Int): RowRuns {
        val starts = IntArray(w + 1)
        val lens = IntArray(w + 1)
        val blacks = BooleanArray(w + 1)
        var runs = 0
        var x = 0
        val off = y * w
        while (x < w) {
            val b = bin[off + x]
            var len = 1
            while (x + len < w && bin[off + x + len] == b) len++
            starts[runs] = x
            lens[runs] = len
            blacks[runs] = b
            runs++
            x += len
        }
        return RowRuns(starts, lens, blacks, runs)
    }

    private fun findSyncCandidates(
        bin: BooleanArray,
        w: Int,
        h: Int,
        deadline: Long
    ): List<SyncCandidate> {
        val normal = ArrayList<SyncCandidate>()
        val aniso = ArrayList<SyncCandidate>()
        val seen = HashSet<Triple<Int, Int, Int>>()
        for (y in 0 until h) {
            // The scan itself is the expensive part on
            // texture-heavy photos; honour the stage budget.
            if (y % 16 == 0 && System.nanoTime() > deadline) break
            val runs = runsOf(bin, w, y)
            if (runs.count < GRID_SIZES.first()) continue
            for (i in 0 until runs.count) {
                if (!runs.blacks[i]) continue
                for (n in GRID_SIZES) {
                    if (i + n > runs.count) continue
                    val cand = matchSyncWindow(bin, w, h, runs, y, i, n)
                        ?: continue
                    val key = Triple(
                        cand.n,
                        cand.boundaries[0].toInt() / 4,
                        cand.centreY.toInt() / 4
                    )
                    if (!seen.add(key)) continue
                    // Normal candidates keep their own cap and
                    // are all tried first; anisotropic ones are
                    // a capped fallback (v1.0.137).
                    val bucket = if (cand.anisotropic) aniso else normal
                    val cap = if (cand.anisotropic) {
                        MAX_ANISO_CANDIDATES
                    } else {
                        MAX_SYNC_CANDIDATES
                    }
                    if (bucket.size < cap) bucket.add(cand)
                    if (normal.size >= MAX_SYNC_CANDIDATES &&
                        aniso.size >= MAX_ANISO_CANDIDATES
                    ) {
                        return normal + aniso
                    }
                }
            }
        }
        return normal + aniso
    }

    /**
     * Check the window of [n] runs starting at [startRun] on row
     * [y] against the sync-row signature and, if it holds, refine
     * it into a [SyncCandidate]: run lengths must drift smoothly
     * (perspective compresses them gradually, never in jumps), a
     * white quiet run at least one module wide must flank both
     * sides (or the segment touches the image edge), and the
     * stripe pattern must persist over a band about one module
     * tall — that band's centre row re-anchors the geometry.
     */
    private fun matchSyncWindow(
        bin: BooleanArray,
        w: Int,
        h: Int,
        runs: RowRuns,
        y: Int,
        startRun: Int,
        n: Int
    ): SyncCandidate? {
        // Cheap pre-filter before any sorting: if most runs in
        // the window are under 3 px the median cannot reach 3
        // either. Random-noise photos die here in one pass
        // instead of flooding the matcher.
        var below3 = 0
        for (k in 0 until n) {
            if (runs.lens[startRun + k] < 3) below3++
        }
        if (below3 > n / 2) return null
        val winLens = IntArray(n) { runs.lens[startRun + it] }
        val median = winLens.sorted()[n / 2]
        // Modules under 3 px at the locate scale are beyond
        // sampling anyway; the floor also keeps random-noise
        // photos (whose runs are 1–2 px) from flooding the
        // candidate list.
        if (median < 3) return null
        for (len in winLens) {
            if (len < median * 0.45 || len > median * 2.2) return null
        }
        for (i in 1 until n) {
            val ratio = winLens[i].toDouble() / winLens[i - 1]
            if (ratio < 0.5 || ratio > 2.0) return null
        }
        if (startRun > 0 && runs.lens[startRun - 1] < median) {
            return null
        }
        val endRun = startRun + n - 1
        if (endRun + 1 < runs.count &&
            runs.lens[endRun + 1] < median
        ) {
            return null
        }
        val b = FloatArray(n + 1)
        b[0] = runs.starts[startRun].toFloat()
        for (c in 0 until n) b[c + 1] = b[c] + winLens[c]
        // The sync row is a solid stripe pattern: the same
        // signature holds on every row of its band. Sample a few
        // module centres to walk the band out from this row.
        fun patternAt(yy: Int): Boolean {
            if (yy < 0 || yy >= h) return false
            for (c in intArrayOf(0, 1, 2, n - 1)) {
                val cx = ((b[c] + b[c + 1]) / 2f)
                    .toInt().coerceIn(0, w - 1)
                if (bin[yy * w + cx] != (c % 2 == 0)) return false
            }
            return true
        }
        val walkCap = median * 3
        var yTop = y
        var walked = 0
        while (walked < walkCap && patternAt(yTop - 1)) {
            yTop--
            walked++
        }
        var yBottom = y
        walked = 0
        while (walked < walkCap && patternAt(yBottom + 1)) {
            yBottom++
            walked++
        }
        val bandHeight = (yBottom - yTop + 1).toFloat()
        if (bandHeight > median * 2.4f) return null
        // A normal code's band is about one vertical module
        // tall, and its pitch is isotropic, so the band sits at
        // [ANISO_NORMAL_MIN, 2.4] of the horizontal median. A
        // much thinner band is a vertically squeezed code
        // (v1.0.137 — pre-v1.0.129 saves at 8:3, met again on
        // paper or another screen): admissible down to
        // ANISO_MIN_BAND_RATIO of the median, but only with a
        // real vertical pitch (≥3 px at the locate scale), and
        // flagged so the caller tries it after every normal
        // candidate.
        val anisotropic = bandHeight < median * ANISO_NORMAL_MIN
        if (anisotropic &&
            (bandHeight < median * ANISO_MIN_BAND_RATIO ||
                bandHeight < 3f)
        ) {
            return null
        }
        val centreRow = (yTop + yBottom) / 2
        val centreY = (yTop + yBottom) / 2f
        // Re-measure the boundaries on the centre row: shear
        // shifts the segment sideways between rows, and the
        // sampler anchors to the centre row's own runs.
        var boundaries = b
        if (centreRow != y) {
            val cr = runsOf(bin, w, centreRow)
            var bestStart = -1
            var bestDist = Int.MAX_VALUE
            for (i in 0 until cr.count) {
                if (!cr.blacks[i] || i + n > cr.count) continue
                val d = abs(cr.starts[i] - runs.starts[startRun])
                if (d < bestDist) {
                    bestDist = d
                    bestStart = i
                }
            }
            if (bestStart >= 0 && bestDist <= median) {
                val nb = FloatArray(n + 1)
                nb[0] = cr.starts[bestStart].toFloat()
                for (c in 0 until n) {
                    nb[c + 1] = nb[c] + cr.lens[bestStart + c]
                }
                boundaries = nb
            }
        }
        return SyncCandidate(
            n, boundaries, centreY, bandHeight, anisotropic
        )
    }

    /**
     * Sample the grid on an affine model anchored to a located
     * sync row: row 0's module centres sit on the band's centre
     * line at the measured boundary positions (so horizontal
     * perspective is already in the anchor), and the vertical
     * step vector is searched over tilt (±0.22 rad — the shear
     * axis) and scale (0.80–1.25 — vertical pitch mis-estimate
     * and keystone slack), most likely first. The orientation
     * marker filters each guess before any full sampling.
     */
    private fun tryAffine(
        px: IntArray,
        w: Int,
        h: Int,
        cand: SyncCandidate,
        deadline: Long
    ): Decoded? {
        val n = cand.n
        val b = cand.boundaries
        val avgPitch = (b[n] - b[0]) / n
        if (avgPitch < 2f) return null
        // The mini-sample's offsets follow each axis' own pitch
        // (v1.0.137): a squeezed code's modules are much shorter
        // than wide, and sampling a full horizontal quarter-pitch
        // up and down smears three rows into every cell. For an
        // isotropic candidate bandHeight ≈ avgPitch, so normal
        // codes sample exactly as before.
        val stepX = avgPitch / 4f
        val stepY = cand.bandHeight / 4f
        fun lumAt(cx: Float, cy: Float): Int {
            var sum = 0
            var count = 0
            for (dy in -1..1) {
                for (dx in -1..1) {
                    val sx = (cx + dx * stepX).toInt()
                        .coerceIn(0, w - 1)
                    val sy = (cy + dy * stepY).toInt()
                        .coerceIn(0, h - 1)
                    sum += px[sy * w + sx]
                    count++
                }
            }
            return sum / count
        }
        // Adaptive threshold from the sync row's own extremes,
        // sampled under the model — same rule as stage A.
        val row0 = IntArray(n) {
            lumAt((b[it] + b[it + 1]) / 2f, cand.centreY)
        }
        val lo = row0.min()
        val hi = row0.max()
        if (hi - lo < 40) return null
        val threshold = (lo + hi) / 2
        fun bitAt(cx: Float, cy: Float): Boolean =
            lumAt(cx, cy) < threshold
        val midX = (b[0] + b[n]) / 2f
        // One parameter set: vertical step (stepX, stepY) plus a
        // horizontal squeeze rate — how much the columns draw
        // toward the centre per row (keystone from a tilted
        // camera). The orientation marker filters each guess
        // before any full sampling.
        fun attempt(stepX: Float, stepY: Float, squeeze: Float): Decoded? {
            fun cellX(r: Int, c: Int): Float {
                val top = (b[c] + b[c + 1]) / 2f
                return midX + (top - midX) *
                    (1f - squeeze * r / n) + r * stepX
            }
            fun cellY(r: Int): Float = cand.centreY + r * stepY
            if (!bitAt(cellX(1, 0), cellY(1)) ||
                !bitAt(cellX(1, 1), cellY(1)) ||
                !bitAt(cellX(1, 2), cellY(1)) ||
                bitAt(cellX(1, 3), cellY(1))
            ) {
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
                    if (bitAt(cellX(r, c), cellY(r))) {
                        stream[idx / 8] =
                            (stream[idx / 8].toInt() or
                                (1 shl (7 - idx % 8))).toByte()
                    }
                    idx++
                }
            }
            val data = rsDecode(stream, parityBytes(n)) ?: return null
            val (payload, encrypted) = parseFrame(data) ?: return null
            return Decoded(payload, encrypted, n)
        }
        // Phase 1: fine tilt × scale grid, no squeeze — the
        // common shears and pitch mis-estimates land here.
        val tilts = (0..22).map { (it - 11) * 0.02f }
            .sortedBy { abs(it) }
        val scales = (0..18).map { 0.80f + it * 0.025f }
            .sortedBy { abs(it - 1f) }
        for (tilt in tilts) {
            if (System.nanoTime() > deadline) return null
            val vx = sin(tilt.toDouble()).toFloat() * cand.bandHeight
            val vy = cos(tilt.toDouble()).toFloat() * cand.bandHeight
            for (scale in scales) {
                attempt(vx * scale, vy * scale, 0f)?.let { return it }
            }
        }
        // Phase 2: coarse tilt × scale × squeeze — keystone
        // territory phase 1 cannot express.
        val squeezes = listOf(
            0.05f, 0.10f, 0.15f, 0.20f, 0.25f, 0.30f, 0.35f,
            -0.05f, -0.10f
        )
        for (tilt in listOf(-0.16f, -0.08f, 0f, 0.08f, 0.16f)) {
            if (System.nanoTime() > deadline) return null
            val vx = sin(tilt.toDouble()).toFloat() * cand.bandHeight
            val vy = cos(tilt.toDouble()).toFloat() * cand.bandHeight
            for (scale in listOf(0.9f, 1.0f, 1.1f)) {
                for (squeeze in squeezes) {
                    attempt(vx * scale, vy * scale, squeeze)
                        ?.let { return it }
                }
            }
        }
        return null
    }
}
