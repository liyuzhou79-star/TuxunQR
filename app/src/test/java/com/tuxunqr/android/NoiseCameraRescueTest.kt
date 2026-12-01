package com.tuxunqr.android

import com.google.zxing.common.reedsolomon.GenericGF
import com.google.zxing.common.reedsolomon.ReedSolomonEncoder
import com.tuxunqr.android.qr.NoiseCode
import com.tuxunqr.android.qr.QrAndroid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.CRC32
import kotlin.random.Random

/**
 * v1.0.137: reading a squeezed old noise code through the
 * camera. Saves written before v1.0.129 squeezed square codes
 * to an 8:3 rectangle; the pixel chain has rescued those stills
 * since that version (stage C stretches the whole picture back
 * to a square), but the camera path crops a square out of the
 * frame first, so the whole-picture rescue can never fire when
 * the squeezed code is met again on paper or another screen.
 *
 * Baseline measured before the fix (this same corpus): camera
 * read only the 25-tier at ≤2:1; 8:3 failed at all four
 * rotations and the 41-tier failed even at 2:1. The fix is in
 * the location stage: sync bands much thinner than the
 * horizontal pitch implies are admitted as anisotropic
 * candidates (tried after every normal candidate) and the
 * affine sampler steps each axis by its own pitch. The
 * validation chain is unchanged, so a false accept still needs
 * RS + magic + CRC to pass by chance.
 *
 * Measured boundary, pinned below: the camera reads squeezes
 * up to 4:1 and fails at 4.5:1 (the anisotropic gate floor of
 * 0.24 puts the theoretical limit at ≈4.17:1). The pixel chain
 * rescued everything probed — up to 16:1 at tier 25 — so only
 * the realistic range is pinned there.
 */
class NoiseCameraRescueTest {

    private val payload25 = "123".toByteArray(Charsets.UTF_8)
    private val payload41 =
        ByteArray(100) { ('a'.code + it % 26).toByte() }

    /** The pre-v1.0.129 encoder, replicated (frame + zero fill
     *  + RS, tail cells LCG-filled) — same replica as
     *  NoiseSaveFixTest: old saves were written by this encoder
     *  and then squeezed by the old save-size logic. */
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

    private fun scaleCentre(
        px: IntArray, sw: Int, sh: Int, dw: Int, dh: Int
    ): IntArray {
        val out = IntArray(dw * dh)
        for (y in 0 until dh) {
            val sy = ((y + 0.5) * sh / dh).toInt()
                .coerceIn(0, sh - 1)
            for (x in 0 until dw) {
                val sx = ((x + 0.5) * sw / dw).toInt()
                    .coerceIn(0, sw - 1)
                out[y * dw + x] = px[sy * sw + sx]
            }
        }
        return out
    }

    private fun rotate90Img(
        px: IntArray, w: Int, h: Int
    ): Triple<IntArray, Int, Int> {
        val out = IntArray(px.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                out[x * h + (h - 1 - y)] = px[y * w + x]
            }
        }
        return Triple(out, h, w)
    }

    /** Native render squeezed to width [w] and height
     *  w/[ratio], then rotated [rot] quarter turns. */
    private fun shapedImage(
        payload: ByteArray,
        legacy: Boolean,
        modulePx: Int,
        ratio: Double,
        w: Int,
        rot: Int
    ): Triple<IntArray, Int, Int> {
        val grid = if (legacy) {
            legacyEncode(payload, false)
        } else {
            NoiseCode.encode(payload, false)!!
        }
        val (px, side) = NoiseCode.renderToPixels(grid, modulePx)
        val h = (w / ratio).toInt().coerceAtLeast(1)
        var img = scaleCentre(px, side, side, w, h)
        var iw = w
        var ih = h
        repeat(rot) {
            val r = rotate90Img(img, iw, ih)
            img = r.first; iw = r.second; ih = r.third
        }
        return Triple(img, iw, ih)
    }

    /** Place the shaped code in a 1280×720 camera frame (white
     *  background, centred plus [dx]/[dy]) and run the
     *  production camera noise attempt on it. */
    private fun cameraDecode(
        payload: ByteArray,
        legacy: Boolean,
        modulePx: Int,
        ratio: Double,
        rot: Int = 0,
        widthPx: Int = 660,
        dx: Int = 0,
        dy: Int = 0
    ): com.tuxunqr.android.qr.DecodedCode? {
        val (img, iw, ih) = shapedImage(
            payload, legacy, modulePx, ratio, widthPx, rot
        )
        val frame = ByteArray(1280 * 720) { 255.toByte() }
        val x0 = (1280 - iw) / 2 + dx
        val y0 = (720 - ih) / 2 + dy
        for (y in 0 until ih) {
            for (x in 0 until iw) {
                frame[(y0 + y) * 1280 + (x0 + x)] =
                    img[y * iw + x].toByte()
            }
        }
        return QrAndroid.noiseFromYPlane(frame, 1280, 720)
    }

    private fun assertCameraReads(
        payload: ByteArray,
        legacy: Boolean,
        modulePx: Int,
        ratio: Double,
        rot: Int = 0,
        widthPx: Int = 660,
        dx: Int = 0,
        dy: Int = 0
    ) {
        val hit = cameraDecode(
            payload, legacy, modulePx, ratio, rot, widthPx, dx, dy
        )
        assertNotNull(
            "ratio=$ratio rot=$rot w=$widthPx dx=$dx dy=$dy", hit
        )
        assertEquals(
            String(payload, Charsets.UTF_8), hit!!.text
        )
        assertEquals(NoiseCode.FORMAT_NAME, hit.format)
    }

    @Test
    fun cameraReadsSqueezedOldSavesUpright() {
        // The user's exact shape (8:3) and its neighbours, the
        // small tier and a mid tier, old and new encoders.
        for (ratio in listOf(2.0, 2.67, 3.0, 3.5, 4.0)) {
            assertCameraReads(payload25, true, 16, ratio)
        }
        for (ratio in listOf(2.0, 2.67, 3.0)) {
            assertCameraReads(payload41, false, 12, ratio)
        }
    }

    @Test
    fun cameraReadsSqueezedOldSavesRotated() {
        // 90/270 make the squeezed code a tall strip in the
        // frame; the decoder's rotation passes turn it wide
        // again and the anisotropic candidates anchor it.
        for (ratio in listOf(2.67, 3.0)) {
            for (rot in listOf(1, 2, 3)) {
                assertCameraReads(payload25, true, 16, ratio, rot)
            }
        }
    }

    @Test
    fun cameraReadsSqueezedOffCentreAndSmaller() {
        assertCameraReads(payload25, true, 16, 2.67, dy = 80)
        assertCameraReads(payload25, true, 16, 2.67, dy = -80)
        assertCameraReads(
            payload25, true, 16, 2.67, widthPx = 480
        )
        assertCameraReads(
            payload41, false, 12, 2.67, widthPx = 480
        )
    }

    @Test
    fun cameraSqueezeBoundaryIsFourToOne() {
        // The anisotropic gate admits bands down to 0.24× the
        // horizontal median (≈4.17:1); 4.5:1 and beyond stay
        // unreadable — a documented limit, not an accident.
        for (ratio in listOf(4.5, 5.0)) {
            assertNull(
                "ratio=$ratio",
                cameraDecode(payload25, true, 16, ratio)
            )
        }
    }

    @Test
    fun pixelRescueCoversWideRatiosAndRotations() {
        // The still-image chain (stage C) already rescued all
        // of these before this version; pinned so the camera
        // work cannot silently narrow it.
        for (ratio in listOf(2.0, 2.67, 3.0, 3.5, 4.0, 6.0)) {
            val (img, iw, ih) = shapedImage(
                payload25, true, 16, ratio, 1024, 0
            )
            val d = NoiseCode.decodeFromPixels(img, iw, ih)
            assertNotNull("ratio=$ratio", d)
            assertTrue(payload25.contentEquals(d!!.payload))
        }
        for (rot in listOf(1, 2, 3)) {
            val (img, iw, ih) = shapedImage(
                payload25, true, 16, 2.67, 1024, rot
            )
            val d = NoiseCode.decodeFromPixels(img, iw, ih)
            assertNotNull("rot=$rot", d)
            assertTrue(payload25.contentEquals(d!!.payload))
        }
        for (ratio in listOf(2.67, 3.0)) {
            val (img, iw, ih) = shapedImage(
                payload41, false, 12, ratio, 1024, 0
            )
            val d = NoiseCode.decodeFromPixels(img, iw, ih)
            assertNotNull("tier41 ratio=$ratio", d)
            assertTrue(payload41.contentEquals(d!!.payload))
        }
    }

    @Test
    fun anisotropicGateAdmitsNoTexture() {
        // The thinner band gate is the new false-accept surface:
        // horizontal blinds (alternating bands — sync-like rows
        // everywhere) and plain sensor noise must both stay
        // rejected through the camera attempt.
        val blinds = ByteArray(1280 * 720) { i ->
            val y = i / 1280
            if ((y / 6) % 2 == 0) 20.toByte() else 235.toByte()
        }
        assertNull(QrAndroid.noiseFromYPlane(blinds, 1280, 720))
        val rnd = Random(11)
        val noise = ByteArray(1280 * 720) {
            rnd.nextInt(0, 256).toByte()
        }
        assertNull(QrAndroid.noiseFromYPlane(noise, 1280, 720))
    }
}
