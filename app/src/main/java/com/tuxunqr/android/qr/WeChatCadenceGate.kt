package com.tuxunqr.android.qr

/**
 * Scheduling gate for the WeChat cadence pass (v1.0.168).
 *
 * A single WeChat call can take seconds on noise-heavy frames
 * (measured on the desktop build of the shipped core: ~5 s on
 * a synthetic noise frame), so the camera path dispatches it
 * to a dedicated executor instead of running it inline on the
 * analyzer thread. This gate is the whole concurrency policy,
 * kept pure so it is unit-testable:
 *
 *  - At most one call in flight. [tryDispatch] returns null
 *    while a call is outstanding; that cadence beat is simply
 *    skipped, exactly like a miss.
 *  - Results can go stale. [invalidate] bumps the generation
 *    whenever the scan state resets (camera rebind, pause);
 *    [complete] reports whether the finishing call's token
 *    still belongs to the current generation. A stale result
 *    is dropped, never fed to the confirmation tracker.
 *  - [complete] always clears the in-flight flag, stale or
 *    not: the native side really is free again either way.
 *
 * All methods are synchronized; callers are the analyzer
 * thread, the WeChat executor thread and the composition
 * thread (reset sites).
 */
class WeChatCadenceGate {

    private var generation: Long = 0L
    private var inFlight: Boolean = false

    /**
     * Ask permission to dispatch one call. Returns the token
     * to hand back to [complete], or null when a call is
     * already in flight.
     */
    @Synchronized
    fun tryDispatch(): Long? {
        if (inFlight) return null
        inFlight = true
        return generation
    }

    /**
     * A dispatched call has finished. Returns true when its
     * result is still current and may be used; false when the
     * gate was invalidated while it ran.
     */
    @Synchronized
    fun complete(token: Long): Boolean {
        inFlight = false
        return token == generation
    }

    /** Scan state reset: outstanding results become stale. */
    @Synchronized
    fun invalidate() {
        generation++
    }

    /** Whether a call is currently outstanding (tests). */
    @Synchronized
    fun isInFlight(): Boolean = inFlight
}
