package com.tuxunqr.android

import com.tuxunqr.android.widget.WidgetLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLogicTest {

    @Test
    fun targetsMatchTheShortcutVocabulary() {
        // MainActivity forwards the "target" extra into NavTargetBus,
        // and TuxunQRApp only understands these two strings — the
        // same ones res/xml/shortcuts.xml uses.
        assertEquals("scan", WidgetLogic.TARGET_SCAN)
        assertEquals("create", WidgetLogic.TARGET_CREATE)
    }

    @Test
    fun zonesMapToTheirTargets() {
        assertEquals(
            WidgetLogic.TARGET_SCAN,
            WidgetLogic.targetFor(WidgetLogic.Zone.SCAN)
        )
        assertEquals(
            WidgetLogic.TARGET_CREATE,
            WidgetLogic.targetFor(WidgetLogic.Zone.CREATE)
        )
    }
}
