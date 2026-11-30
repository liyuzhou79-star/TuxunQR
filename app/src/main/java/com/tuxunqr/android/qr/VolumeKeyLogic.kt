package com.tuxunqr.android.qr

/**
 * Whether a hardware key press should toggle the scan torch
 * (v1.0.66). Pure values only — the key codes mirror
 * android.view.KeyEvent so this stays JVM-testable; the test pins
 * them against the platform numbers.
 *
 * The torch follows the key only while the scan page is showing
 * and the bound camera actually has a flash unit: everywhere else
 * the volume keys must keep doing their normal job. A held key
 * fires repeated downs (repeatCount > 0); those never toggle, so
 * holding the key lights (or kills) the torch exactly once
 * instead of strobing it.
 */
object VolumeKeyLogic {

    /** Same value as KeyEvent.KEYCODE_VOLUME_UP. */
    const val KEYCODE_VOLUME_UP = 24

    /** Same value as KeyEvent.KEYCODE_VOLUME_DOWN. */
    const val KEYCODE_VOLUME_DOWN = 25

    fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KEYCODE_VOLUME_UP || keyCode == KEYCODE_VOLUME_DOWN

    fun shouldToggle(
        keyCode: Int,
        repeatCount: Int,
        onScanPage: Boolean,
        hasFlashUnit: Boolean
    ): Boolean =
        isVolumeKey(keyCode) && repeatCount == 0 && onScanPage && hasFlashUnit
}
