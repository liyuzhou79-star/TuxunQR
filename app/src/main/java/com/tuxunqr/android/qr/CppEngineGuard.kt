package com.tuxunqr.android.qr

/**
 * Fault policy for the zxing-cpp engine (v1.0.174), extracted
 * from [ZxingCppEngine] as a pure class so the policy itself
 * is unit-testable. Before this version ANY failure — the .so
 * failing to load, a reader that would not construct, a
 * single native read throwing, one result failing to
 * convert — latched the whole engine off for the rest of the
 * session. That made one bad hit existential: the GS1
 * DataBar ban of v1.0.170 existed precisely because a variant
 * hit would have thrown inside the native read and killed
 * the primary engine for the session.
 *
 * The DataBar fix itself is the in-house JNI name-table patch
 * (v1.0.173, docs/ZXING_BUILD.md) — this guard is the second
 * line of defence, for any future unmapped return or native
 * surprise, and it separates the failure kinds:
 *
 *  - Construction / load failure: the engine is fundamentally
 *    unusable on this device; latch off for the session (the
 *    historical behaviour, kept).
 *  - A single read throwing: only that read is void — the
 *    caller falls back to the Java chain for that frame, so
 *    other codes in the frame still surface. Counted, never
 *    latched once any read has succeeded.
 *  - Reads failing [LATCH_AFTER_CONSECUTIVE_FAILURES] times
 *    in a row with NO success ever: the .so is judged broken
 *    outright (not merely unlucky), latch rather than pay an
 *    exception per frame forever.
 *  - A single result that cannot be converted, or whose
 *    format name is outside the app's known set: dropped on
 *    its own and counted; the rest of the frame's results
 *    stand.
 *
 * The latch is sticky: once latched, nothing here un-latches
 * (readers are not even constructed while latched, so no
 * success can arrive to argue otherwise).
 */
class CppEngineGuard {

    /** True once the engine is latched off for the session. */
    var latched: Boolean = false
        private set

    /** Total read calls that threw, over the session. */
    var readFailures: Int = 0
        private set

    /** Read failures since the last successful read. */
    var consecutiveReadFailures: Int = 0
        private set

    /** Single results dropped in conversion (bad shape or a
     *  format name outside the app's known set). */
    var droppedResults: Int = 0
        private set

    private var everSucceeded: Boolean = false

    /** The native library would not load or a reader would
     *  not construct: fundamental, latch immediately. */
    fun onConstructionFailure() {
        latched = true
    }

    /** A native read call completed (empty result list is a
     *  perfectly good success — the call itself worked). */
    fun onReadSuccess() {
        everSucceeded = true
        consecutiveReadFailures = 0
    }

    /** A native read call threw. Voids that call only; latches
     *  solely in the never-succeeded streak case above. */
    fun onReadFailure() {
        readFailures++
        consecutiveReadFailures++
        if (!everSucceeded &&
            consecutiveReadFailures >= LATCH_AFTER_CONSECUTIVE_FAILURES
        ) {
            latched = true
        }
    }

    /** One result was dropped in conversion; its frame-mates
     *  are unaffected. */
    fun onResultDropped() {
        droppedResults++
    }

    companion object {
        const val LATCH_AFTER_CONSECUTIVE_FAILURES = 5
    }
}
