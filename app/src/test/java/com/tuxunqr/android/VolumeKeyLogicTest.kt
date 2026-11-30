package com.tuxunqr.android

import com.tuxunqr.android.qr.VolumeKeyLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.66: the volume keys toggle the scan torch only in the one
 * situation where that is safe — scan page showing, camera with
 * a flash unit bound, fresh (non-repeat) press.
 */
class VolumeKeyLogicTest {

    @Test
    fun keyCodesMirrorThePlatformValues() {
        // android.view.KeyEvent.KEYCODE_VOLUME_UP / _DOWN.
        assertEquals(24, VolumeKeyLogic.KEYCODE_VOLUME_UP)
        assertEquals(25, VolumeKeyLogic.KEYCODE_VOLUME_DOWN)
    }

    @Test
    fun bothVolumeKeysToggleOnTheScanPageWithFlash() {
        assertTrue(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_UP,
                repeatCount = 0, onScanPage = true, hasFlashUnit = true
            )
        )
        assertTrue(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_DOWN,
                repeatCount = 0, onScanPage = true, hasFlashUnit = true
            )
        )
    }

    @Test
    fun heldKeyRepeatsNeverToggle() {
        assertFalse(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_UP,
                repeatCount = 1, onScanPage = true, hasFlashUnit = true
            )
        )
        assertFalse(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_DOWN,
                repeatCount = 7, onScanPage = true, hasFlashUnit = true
            )
        )
    }

    @Test
    fun offTheScanPageTheKeysKeepTheirNormalJob() {
        assertFalse(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_UP,
                repeatCount = 0, onScanPage = false, hasFlashUnit = true
            )
        )
        assertFalse(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_DOWN,
                repeatCount = 0, onScanPage = false, hasFlashUnit = false
            )
        )
    }

    @Test
    fun withoutAFlashUnitNothingIsIntercepted() {
        assertFalse(
            VolumeKeyLogic.shouldToggle(
                VolumeKeyLogic.KEYCODE_VOLUME_UP,
                repeatCount = 0, onScanPage = true, hasFlashUnit = false
            )
        )
    }

    @Test
    fun otherKeysNeverToggle() {
        // KEYCODE_BACK = 4, KEYCODE_CAMERA = 27, KEYCODE_ENTER = 66.
        for (keyCode in listOf(4, 27, 66)) {
            assertFalse(
                "key $keyCode",
                VolumeKeyLogic.shouldToggle(
                    keyCode,
                    repeatCount = 0, onScanPage = true, hasFlashUnit = true
                )
            )
        }
        assertTrue(VolumeKeyLogic.isVolumeKey(VolumeKeyLogic.KEYCODE_VOLUME_UP))
        assertTrue(VolumeKeyLogic.isVolumeKey(VolumeKeyLogic.KEYCODE_VOLUME_DOWN))
        assertFalse(VolumeKeyLogic.isVolumeKey(4))
    }
}
