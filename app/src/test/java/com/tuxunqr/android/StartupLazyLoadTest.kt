package com.tuxunqr.android

import android.content.ContextWrapper
import com.tuxunqr.android.qr.WeChatQrEngine
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Startup / first-scan laziness contract (v1.0.180): the WeChat
 * fallback engine must cost nothing until a frame actually
 * reaches it. attach() — the one call the app root makes during
 * composition — only stores the application context: it must
 * not load the native library, copy the model files, or latch
 * a failure. On this JVM any native attempt would throw and
 * latch the engine off, flipping [WeChatQrEngine.available];
 * the assertion is written state-relative so it holds whatever
 * order the suite runs the classes in. The Context is a
 * ContextWrapper over null — the SDK's Context is abstract,
 * and a wrapper is the lightest fake that compiles and runs
 * under both the real SDK and the local stub tree.
 */
class StartupLazyLoadTest {

    @Test
    fun attachStoresContextAndInitialisesNothing() {
        val before = WeChatQrEngine.available
        WeChatQrEngine.attach(ContextWrapper(null))
        assertEquals(before, WeChatQrEngine.available)
        // A second attach (a recomposed root, say) is equally free.
        WeChatQrEngine.attach(ContextWrapper(null))
        assertEquals(before, WeChatQrEngine.available)
    }
}
