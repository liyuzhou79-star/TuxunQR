package com.tuxunqr.android.qr

/**
 * Which scan-page toggles survive leaving the page (v1.0.64).
 *
 * Remembered: continuous mode and the front/back camera choice —
 * both are habits the user picked deliberately and expects to find
 * as they left them. Not remembered: the torch. It always starts
 * off on entry, on purpose — a torch left on from last time would
 * drain the battery and surprise the user, so [entryState] returns
 * torchOn = false even if a stored map somehow carries a torch
 * entry. The rule lives here, in one place, pinned by tests,
 * instead of relying on nobody ever writing that key.
 *
 * Like the recent create types, this is a device habit and stays
 * out of full backups (design card, v1.0.64).
 */
object ScanMemoryLogic {

    const val KEY_CONTINUOUS = "continuous"
    const val KEY_FRONT_CAMERA = "frontCamera"
    const val KEY_TORCH = "torch"

    /** Toggle keys restored on entry. */
    val REMEMBERED: Set<String> = setOf(KEY_CONTINUOUS, KEY_FRONT_CAMERA)

    /** Toggle keys that always start from their safe default. */
    val FORGOTTEN: Set<String> = setOf(KEY_TORCH)

    /** The toggle state the scan page opens with. */
    data class EntryState(
        val continuous: Boolean,
        val frontCamera: Boolean,
        val torchOn: Boolean
    )

    /**
     * Resolve the entry state from what was stored. Missing keys
     * fall back to the long-standing defaults (continuous off,
     * back camera); the torch is off on entry unconditionally.
     */
    fun entryState(stored: Map<String, Boolean>): EntryState = EntryState(
        continuous = stored[KEY_CONTINUOUS] ?: false,
        frontCamera = stored[KEY_FRONT_CAMERA] ?: false,
        torchOn = false
    )

    /**
     * What gets written back when a remembered toggle changes:
     * exactly the remembered keys, never the torch.
     */
    fun persist(continuous: Boolean, frontCamera: Boolean): Map<String, Boolean> =
        mapOf(
            KEY_CONTINUOUS to continuous,
            KEY_FRONT_CAMERA to frontCamera
        )
}
