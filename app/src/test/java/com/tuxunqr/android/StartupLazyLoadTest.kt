package com.tuxunqr.android

import com.tuxunqr.android.qr.WeChatQrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Startup / first-scan laziness contract (v1.0.180), the half
 * of it this JVM suite can reach. The WeChat fallback engine
 * must cost nothing until a frame actually reaches its decode
 * entry:
 *
 * - Reading [WeChatQrEngine.available] (a diagnostics bit the
 *   UI layer may poll) never initialises anything.
 * - A decode call rejected on geometry grounds returns before
 *   any native initialisation is attempted — the engine's
 *   state bit is exactly where it was.
 *
 * Both assertions are state-relative so they hold whatever
 * order the suite runs the classes in (a sibling test may
 * already have latched the engine off by attempting a real
 * decode on this native-less JVM).
 *
 * What this test deliberately does NOT do is call attach():
 * attach is a one-line field store (verified by the code
 * audit in the v1.0.180 checkpoint — its body contains no
 * loadLibrary, no model copy, no nativeInit; ensureReady is
 * reachable only from decodeGray), and it cannot be invoked
 * here at all: the CI unit-test android.jar throws on ANY
 * Android class instantiation, which is why no test in this
 * suite touches an Android class. (First version of this
 * test tried exactly that and failed CI twice — abstract
 * class at compile time, stub exception at run time. The
 * decode-side pins below are the enforceable half.)
 */
class StartupLazyLoadTest {

    @Test
    fun availabilityReadsDoNotInitialise() {
        val before = WeChatQrEngine.available
        repeat(3) { WeChatQrEngine.available }
        assertEquals(before, WeChatQrEngine.available)
    }

    @Test
    fun rejectedDecodeAttemptsDoNotInitialise() {
        val before = WeChatQrEngine.available
        // Geometry rejections: empty, negative, undersized.
        assertNull(WeChatQrEngine.decodeGray(ByteArray(0), 0, 0))
        assertNull(WeChatQrEngine.decodeGray(ByteArray(10), -1, 10))
        assertNull(WeChatQrEngine.decodeGray(ByteArray(99), 10, 10))
        assertEquals(before, WeChatQrEngine.available)
    }
}
