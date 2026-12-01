package com.tuxunqr.android

import com.google.zxing.common.reedsolomon.GenericGF
import com.google.zxing.common.reedsolomon.ReedSolomonEncoder
import com.tuxunqr.android.qr.GalleryImportLogic
import com.tuxunqr.android.qr.ImageSizeLogic
import com.tuxunqr.android.qr.NoiseCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.CRC32

/**
 * v1.0.129 regression pins for the noise-code save bug a user
 * hit on a real device: codes the app generated could not be
 * read back from the app's own saved images. Two generation-side
 * causes, both pinned here:
 *
 *  1. The data area past the frame stayed 0x00, rendering as a
 *     big white hole in the middle of short-payload codes. The
 *     fill is now the format doc's CRC-seeded noise.
 *  2. The save-size logic squeezed every non-QR format to the
 *     1D barcode ratio, so saved square codes came out 8:3 and
 *     no sampler could read them. Square formats now save
 *     square, PDF417 at its native 2:1.
 *
 * Plus the rescue for pictures already saved the old way: a
 * ≥2:1 picture gets one more decode pass stretched back to a
 * square (stage C in NoiseCode).
 */
class NoiseSaveFixTest {

    private fun scaleNearest(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh).toInt().coerceIn(0, sh - 1)
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw).toInt()
                    .coerceIn(0, sw - 1)
                out[y * dw + x] = px[sy * sw + sx]
            }
        }
        return out
    }

    /** Render a grid natively, then scale it the way the save
     *  path does (Bitmap.createScaledBitmap with filter=false —
     *  nearest neighbour) to [format]'s target dimensions at
     *  [size], and decode the result. */
    private fun saveAndDecode(
        grid: Array<BooleanArray>,
        format: String,
        size: Int
    ): NoiseCode.Decoded? {
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val (w, h) = ImageSizeLogic.targetDimensions(format, size)
        val scaled = scaleNearest(px, side, side, w, h)
        return NoiseCode.decodeFromPixels(scaled, w, h)
    }

    @Test
    fun encodedGridHasNoBlankDataRow() {
        // The user's shape: a short payload on the smallest tier,
        // and one tier up. Before the fill fix, most data rows of
        // these grids were entirely white (0x00 stream bytes).
        for (payload in listOf(
            "hello123".toByteArray(Charsets.UTF_8),
            ByteArray(60) { (it * 3 % 253).toByte() }
        )) {
            val grid = NoiseCode.encode(payload, false)!!
            for (r in 1 until grid.size) {
                assertTrue(
                    "row $r of ${grid.size} grid is all white",
                    grid[r].any { it }
                )
            }
        }
    }

    @Test
    fun saveDimensionsKeepNativeAspect() {
        for (size in ImageSizeLogic.CHOICES) {
            for (format in listOf("NOISE", "DATA_MATRIX", "AZTEC")) {
                assertEquals(
                    "$format at $size", size to size,
                    ImageSizeLogic.targetDimensions(format, size)
                )
            }
            assertEquals(
                "PDF_417 at $size", size to size / 2,
                ImageSizeLogic.targetDimensions("PDF_417", size)
            )
            // 1D keeps the historical ratio at the standard tier.
            assertEquals(
                "CODE_128 at $size",
                size to size * 360 / 960,
                ImageSizeLogic.targetDimensions("CODE_128", size)
            )
            assertEquals(
                "QR_CODE at $size", size to size,
                ImageSizeLogic.targetDimensions("QR_CODE", size)
            )
        }
    }

    @Test
    fun savedNoiseImagesDecodeAtEverySaveSize() {
        // The end-to-end shape that was missing from every drill
        // corpus before this version: generate → scale to the
        // save size → decode through the production pixel chain.
        for (payload in listOf(
            "hello123".toByteArray(Charsets.UTF_8),
            ByteArray(60) { (it * 3 % 253).toByte() }
        )) {
            val grid = NoiseCode.encode(payload, false)!!
            for (size in ImageSizeLogic.CHOICES) {
                val decoded = saveAndDecode(grid, "NOISE", size)
                assertNotNull("save size $size", decoded)
                assertTrue(
                    payload.contentEquals(decoded!!.payload)
                )
                assertFalse(decoded.encrypted)
            }
        }
    }

    /** The pre-v1.0.129 encoder, replicated: frame + zero fill +
     *  RS, tail cells LCG-filled. Codes written by old versions
     *  in their native shape must still decode. */
    private fun legacyEncode(
        payload: ByteArray,
        encrypted: Boolean
    ): Array<BooleanArray> {
        val n = NoiseCode.gridSizeFor(payload.size)!!
        val frame = ByteArray(10 + payload.size)
        frame[0] = 0x54; frame[1] = 0x4E; frame[2] = 1
        frame[3] = (if (encrypted) 1 else 0).toByte()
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
        val dataCells = n * (n - 1) - 4
        val total = dataCells / 8
        val parity = total / 4
        val data = ByteArray(total - parity)
        frame.copyInto(data)
        val ints = IntArray(total)
        for (i in data.indices) ints[i] = data[i].toInt() and 0xFF
        ReedSolomonEncoder(GenericGF.QR_CODE_FIELD_256)
            .encode(ints, parity)
        val stream = ByteArray(total) { ints[it].toByte() }
        val grid = Array(n) { BooleanArray(n) }
        for (c in 0 until n) grid[0][c] = c % 2 == 0
        grid[1][0] = true; grid[1][1] = true
        grid[1][2] = true; grid[1][3] = false
        val totalBits = total * 8
        var idx = 0
        var lcg = v
        for (r in 1 until n) {
            for (c in 0 until n) {
                if (r == 1 && c < 4) continue
                val bit = if (idx < totalBits) {
                    val b = stream[idx / 8].toInt()
                    (b shr (7 - idx % 8)) and 1 == 1
                } else {
                    lcg = lcg * 6364136223846793005L +
                        1442695040888963407L
                    (lcg ushr 63) == 1L
                }
                grid[r][c] = bit
                idx++
            }
        }
        return grid
    }

    @Test
    fun legacyZeroFilledCodesStillDecode() {
        val payload = "hello123".toByteArray(Charsets.UTF_8)
        val grid = legacyEncode(payload, false)
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        assertTrue(payload.contentEquals(decoded!!.payload))
    }

    @Test
    fun newCodesStillDecodeFromLegacyShapedStream() {
        // The other direction is structural (the decoder never
        // reads the fill), but pin it anyway: a new grid's rows
        // past the frame are noise, yet the payload round-trips.
        val payload = "hello123".toByteArray(Charsets.UTF_8)
        val grid = NoiseCode.encode(payload, false)!!
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        assertEquals("hello123", decoded!!.toText())
    }

    @Test
    fun squashedOldSaveDecodesThroughAspectRescue() {
        // The user's exact failure shape: native render squeezed
        // to 1024x384 (the old save output at the 1024 size).
        val payload = "123".toByteArray(Charsets.UTF_8)
        val grid = legacyEncode(payload, false)
        val (px, side) = NoiseCode.renderToPixels(grid, 16)
        val squashed = scaleNearest(px, side, side, 1024, 384)
        val decoded = NoiseCode.decodeFromPixels(squashed, 1024, 384)
        assertNotNull(decoded)
        assertEquals("123", decoded!!.toText())
        // And at the other two old save shapes.
        for ((w, h) in listOf(512 to 192, 2048 to 768)) {
            val sq = scaleNearest(px, side, side, w, h)
            val d = NoiseCode.decodeFromPixels(sq, w, h)
            assertNotNull("$w x $h", d)
            assertEquals("123", d!!.toText())
        }
    }

    @Test
    fun aspectRescueGateAndSquashPredicate() {
        assertTrue(NoiseCode.aspectRescueApplies(1024, 384))
        assertTrue(NoiseCode.aspectRescueApplies(384, 1024))
        assertFalse(NoiseCode.aspectRescueApplies(1920, 1080))
        assertFalse(NoiseCode.aspectRescueApplies(800, 800))
        assertFalse(NoiseCode.aspectRescueApplies(100, 40))
        assertTrue(GalleryImportLogic.looksLikeSquashedSave(1024, 384))
        assertTrue(GalleryImportLogic.looksLikeSquashedSave(512, 192))
        assertTrue(GalleryImportLogic.looksLikeSquashedSave(2048, 768))
        assertFalse(GalleryImportLogic.looksLikeSquashedSave(1920, 1080))
        assertFalse(GalleryImportLogic.looksLikeSquashedSave(1024, 1024))
        assertFalse(GalleryImportLogic.looksLikeSquashedSave(0, 0))
    }
}
