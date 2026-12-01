package com.tuxunqr.android.qr

/**
 * Cross-frame confirmation for camera scans (v1.0.99): the
 * single place that decides when a decoded hit is believed.
 *
 * Why it exists — a real-device report (2026-12-01): pointing
 * the camera at floor tiles (a regular repeating texture, no
 * code anywhere) produced UPC-E "barcodes" that went to the
 * result page and into history. Measured root cause, all
 * verified against the bundled ZXing 3.5.3 jar with this app's
 * exact hint sets:
 *  - Periodic textures give the 1D readers a steady supply of
 *    candidate patterns across the many scan rows TRY_HARDER
 *    samples; a synthetic perspective-stripe texture (bars
 *    widening slowly, like tiles receding) produced 4 hits in
 *    300 frames through the production decode path.
 *  - The UPC/EAN check digit does not save us: ZXing verifies
 *    it (hand-corrupting a valid UPC-E's last digit gets the
 *    decode rejected), but roughly one random candidate in ten
 *    passes it — two of the three numbers in the report are
 *    check-digit-valid. ITF / Codabar / Code 39 have no check
 *    digit at all.
 *  - The fakes are one-frame events with random content: in
 *    1,440 micro-jittered static-texture frames the longest run
 *    of identical fake hits was 1, and the report's three
 *    numbers are all different. A real code held in view, by
 *    contrast, decodes identically on every frame (measured:
 *    all eight tested formats hit 12/12 frames).
 *
 * So a hit is only believed once the same (text + format) has
 * been decoded on [requiredStreak] consecutive decoded frames.
 * One-dimensional formats need 3 (weakest structure, see
 * above); two-dimensional formats need 2 (they carry their own
 * error-correction structure and no texture fake was ever
 * observed for them — 2 only rules out a single-frame fluke);
 * an unknown format falls back to the stricter 3. "Decoded
 * frames" are frames that actually ran the decoder — the same
 * counting the DecodePlan cadence uses; frames the power-save
 * throttle skips never reach this tracker.
 *
 * Anything short of confirmation is invisible: no result page,
 * no history, no vibration or sound (feedback lives downstream
 * of the one call site this gates). Once a code is confirmed,
 * continued identical hits keep passing through — a real code
 * held in front of the camera behaved exactly like that before
 * this gate existed, and de-duplication stays the
 * [ScanDedupGate]'s job. A miss or a different code clears the
 * candidate, so a code that leaves and comes back confirms
 * again from scratch.
 *
 * Pure JVM, unit-testable with frame sequences.
 */
class ScanConfirmTracker {

    private var candidateText: String? = null
    private var candidateFormat: String? = null
    private var streak: Int = 0

    /** Consecutive identical hits currently counted (tests/diagnostics). */
    val currentStreak: Int
        get() = streak

    /**
     * Feed one decoded frame's outcome — a hit, or null when the
     * frame decoded nothing. Returns the code to accept at the
     * exact moment it confirms (and on every later frame while
     * the same code keeps hitting), otherwise null.
     */
    fun onFrame(hit: DecodedCode?): DecodedCode? {
        if (hit == null) {
            clearCandidate()
            return null
        }
        if (hit.text == candidateText && hit.format == candidateFormat) {
            streak++
        } else {
            candidateText = hit.text
            candidateFormat = hit.format
            streak = 1
        }
        return if (streak >= requiredStreak(hit.format)) hit else null
    }

    /** Camera rebound / page state changed: forget any candidate. */
    fun reset() {
        clearCandidate()
    }

    private fun clearCandidate() {
        candidateText = null
        candidateFormat = null
        streak = 0
    }

    companion object {
        /** Formats whose structure is one row of bars: weakest against textures. */
        private val ONE_DIMENSIONAL = setOf(
            "EAN_13", "EAN_8", "UPC_A", "UPC_E",
            "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR"
        )

        private val TWO_DIMENSIONAL = setOf(
            "QR_CODE", "DATA_MATRIX", "AZTEC", "PDF_417"
        )

        const val REQUIRED_1D = 3
        const val REQUIRED_2D = 2

        /** Hits a (text + format) needs in a row before it is believed. */
        fun requiredStreak(format: String?): Int = when (format) {
            in TWO_DIMENSIONAL -> REQUIRED_2D
            in ONE_DIMENSIONAL -> REQUIRED_1D
            else -> REQUIRED_1D // unknown: take the stricter tier
        }
    }
}
