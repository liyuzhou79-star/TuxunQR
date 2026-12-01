package com.tuxunqr.android

import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.SecretEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Noise-code round trips (v1.0.108): encode → render → sample →
 * decode must be lossless for both payload forms, at every grid
 * size, at several render scales, and under quarter turns; and
 * the sampler must reject images that are not noise codes.
 */
class NoiseCodeTest {

    private fun roundTrip(
        payload: ByteArray,
        encrypted: Boolean,
        modulePx: Int = 12
    ): NoiseCode.Decoded? {
        val grid = NoiseCode.encode(payload, encrypted)
        assertNotNull("encode", grid)
        val (px, side) = NoiseCode.renderToPixels(grid!!, modulePx)
        return NoiseCode.decodeFromPixels(px, side, side)
    }

    @Test
    fun plainRoundTripsAtEveryGridSize() {
        // One payload per grid size, sized to just fit it.
        for (n in NoiseCode.GRID_SIZES) {
            val size = NoiseCode.maxPayload(n)
            val payload = ByteArray(size) { (it * 7 % 251).toByte() }
            val decoded = roundTrip(payload, encrypted = false)
            assertNotNull("grid $n", decoded)
            assertTrue(payload.contentEquals(decoded!!.payload))
            assertEquals(false, decoded.encrypted)
            assertEquals(n, decoded.gridSize)
        }
    }

    @Test
    fun encryptedEnvelopeRoundTrip() {
        val envelope = SecretEnvelope.encryptToBytes("噪點密碼測試", "pw")
        val decoded = roundTrip(envelope, encrypted = true)
        assertNotNull(decoded)
        assertEquals(true, decoded!!.encrypted)
        assertEquals(
            "噪點密碼測試",
            SecretEnvelope.decryptBytes(decoded.payload, "pw")
        )
        assertEquals(
            "噪點密碼測試",
            SecretEnvelope.decrypt(decoded.toText(), "pw")
        )
    }

    @Test
    fun scalesAndRotations() {
        val payload = "scale test 123".toByteArray(Charsets.UTF_8)
        for (modulePx in listOf(6, 9, 12, 20)) {
            val grid = NoiseCode.encode(payload, false)!!
            val (px, side) = NoiseCode.renderToPixels(grid, modulePx)
            assertNotNull(
                "modulePx $modulePx",
                NoiseCode.decodeFromPixels(px, side, side)
            )
            // Quarter turns: rotate the pixel array and decode.
            var cur = px
            var w = side
            var h = side
            repeat(3) {
                val out = IntArray(cur.size)
                for (y in 0 until h) {
                    for (x in 0 until w) {
                        out[x * h + (h - 1 - y)] = cur[y * w + x]
                    }
                }
                cur = out
                val t = w; w = h; h = t
                val decoded = NoiseCode.decodeFromPixels(cur, w, h)
                assertNotNull("rotated modulePx $modulePx", decoded)
                assertTrue(payload.contentEquals(decoded!!.payload))
            }
        }
    }

    @Test
    fun damagedModulesWithinRsBudgetStillDecode() {
        val payload = "damage test".toByteArray(Charsets.UTF_8)
        val grid = NoiseCode.encode(payload, false)!!
        // Flip a few scattered data modules (well inside the
        // 25%-parity budget once spread over bytes).
        val n = grid.size
        val damaged = Array(n) { r -> grid[r].copyOf() }
        var flips = 0
        var seed = 42
        while (flips < 6) {
            seed = seed * 1103515245 + 12345
            val r = 2 + ((seed ushr 16) % (n - 2))
            seed = seed * 1103515245 + 12345
            val c = (seed ushr 16) % n
            damaged[r][c] = !damaged[r][c]
            flips++
        }
        val (px, side) = NoiseCode.renderToPixels(damaged, 12)
        val decoded = NoiseCode.decodeFromPixels(px, side, side)
        assertNotNull(decoded)
        assertTrue(payload.contentEquals(decoded!!.payload))
    }

    @Test
    fun nonCodesAreRejected() {
        // A uniform field.
        assertNull(
            NoiseCode.decodeFromPixels(IntArray(400 * 400) { 200 }, 400, 400)
        )
        // Random noise pixels.
        val rnd = Random(7)
        assertNull(
            NoiseCode.decodeFromPixels(
                IntArray(400 * 400) { rnd.nextInt(256) }, 400, 400
            )
        )
        // A checkerboard (sync-like rows but no valid frame).
        val px = IntArray(396 * 396)
        for (y in 0 until 396) {
            for (x in 0 until 396) {
                px[y * 396 + x] = if ((x / 12 + y / 12) % 2 == 0) 0 else 255
            }
        }
        assertNull(NoiseCode.decodeFromPixels(px, 396, 396))
    }

    @Test
    fun oversizePayloadsRefuse() {
        val tooBig = ByteArray(NoiseCode.maxPayload(57) + 1) { 1 }
        assertNull(NoiseCode.encode(tooBig, false))
        assertEquals(false, NoiseCode.fits(tooBig.size))
        assertTrue(NoiseCode.fits(NoiseCode.maxPayload(57)))
    }

    @Test
    fun encodingIsDeterministic() {
        val payload = "same input".toByteArray(Charsets.UTF_8)
        val a = NoiseCode.encode(payload, false)!!
        val b = NoiseCode.encode(payload, false)!!
        for (r in a.indices) {
            assertTrue(a[r].contentEquals(b[r]))
        }
    }
}
