package com.tuxunqr.android

import com.tuxunqr.android.qr.FormatNames
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.qr.ZxingCppEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch-37 closing audit (v1.0.113), JVM side. The desktop JVM
 * cannot load the Android native library, so here the engine
 * runs through its stub: every entry point must quietly return
 * nothing (never throw), and the Java fallback chain must carry
 * the decode on its own — the exact contract a device whose .so
 * fails to load depends on. The native engine's own hit rates
 * were measured on-device-class evidence in v1.0.112 (desktop
 * build of the same 3.0.2 sources over the same corpus).
 */
class EngineChainAuditTest {

    @Test
    fun engineEntryPointsAreQuietlyEmptyWithoutTheNativeLib() {
        assertNull(ZxingCppEngine.decodeYPlane(ByteArray(64 * 64), 64, 64))
        assertTrue(
            ZxingCppEngine.decodeYPlaneMulti(
                ByteArray(64 * 64), 64, 64
            ).isEmpty()
        )
        // Malformed geometry is a quiet nothing, not a crash.
        assertNull(ZxingCppEngine.decodeYPlane(ByteArray(0), 0, 0))
        assertNull(ZxingCppEngine.decodeYPlane(ByteArray(10), 64, 64))
    }

    @Test
    fun javaFallbackChainDecodesOnItsOwn() {
        // The fallback is the whole pre-v1.0.111 production chain;
        // a clean QR through QrCodec.decodeFromPixels proves it
        // is intact underneath the new engine.
        val matrix = QrCodec.encodeQrMatrix("engine-audit", size = 200)
        val size = matrix.width
        val pixels = IntArray(size * size) { 0xFFFFFFFF.toInt() }
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) {
                    pixels[y * size + x] = 0xFF000000.toInt()
                }
            }
        }
        val hit = QrCodec.decodeFromPixels(pixels, size, size)
        assertNotNull(hit)
        assertEquals("engine-audit", hit!!.text)
        assertEquals("QR_CODE", hit.format)
    }

    @Test
    fun everyEngineFormatHasARealDisplayName() {
        // The 13 formats the engine is configured to request,
        // each pinned to the exact name result/history rows show
        // (ITF's display name really is "ITF" — the mapping is
        // explicit in FormatNames, not a fallthrough).
        val expected = mapOf(
            "QR_CODE" to "QR 碼",
            "DATA_MATRIX" to "Data Matrix",
            "AZTEC" to "Aztec",
            "PDF_417" to "PDF417",
            "EAN_13" to "EAN-13",
            "EAN_8" to "EAN-8",
            "UPC_A" to "UPC-A",
            "UPC_E" to "UPC-E",
            "CODE_128" to "Code 128",
            "CODE_39" to "Code 39",
            "CODE_93" to "Code 93",
            "ITF" to "ITF",
            "CODABAR" to "Codabar"
        )
        for ((format, name) in expected) {
            assertEquals(name, FormatNames.displayName(format))
        }
    }
}
