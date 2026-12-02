package com.tuxunqr.android

import com.tuxunqr.android.qr.WeChatQrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The WeChat fallback engine's failure contract (v1.0.167):
 * on any JVM without the native library — which includes
 * every unit-test run — the engine must be a polite no-op:
 * bad input is rejected without touching native code, a real
 * decode attempt misses (never throws, never invents a hit),
 * and the failure latches so later calls stay cheap. The
 * native hit path itself is exercised by the desktop bench
 * over the shared C++ core (docs/ENGINE_COMPARISON.md).
 */
class WeChatEngineContractTest {

    @Test
    fun badGeometryIsRejectedWithoutNative() {
        assertNull(WeChatQrEngine.decodeGray(ByteArray(0), 0, 0))
        assertNull(WeChatQrEngine.decodeGray(ByteArray(10), -1, 10))
        assertNull(WeChatQrEngine.decodeGray(ByteArray(10), 10, -1))
        // Buffer smaller than width*height.
        assertNull(WeChatQrEngine.decodeGray(ByteArray(99), 10, 10))
    }

    @Test
    fun decodeOnJvmWithoutNativeLibraryMissesAndLatches() {
        val gray = ByteArray(64 * 64) { 0xFF.toByte() }
        assertNull(WeChatQrEngine.decodeGray(gray, 64, 64))
        // The load failure latched: the engine reports itself
        // unavailable and keeps missing instead of retrying.
        assertFalse(WeChatQrEngine.available)
        assertNull(WeChatQrEngine.decodeGray(gray, 64, 64))
        assertEquals(false, WeChatQrEngine.available)
    }
}
