package com.tuxunqr.android.qr

/**
 * Cross-frame confirmation for camera scans (v1.0.99, cadence
 * gaps v1.0.100): the single place that decides when a decoded
 * hit is believed.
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
 *    widening slowly, like tiles receding) produced 22 hits in
 *    1,200 frames through the production decode path.
 *  - The UPC/EAN check digit does not save us: ZXing verifies
 *    it (hand-corrupting a valid UPC-E's last digit gets the
 *    decode rejected), but roughly one random candidate in ten
 *    passes it — two of the three numbers in the report are
 *    check-digit-valid. ITF / Codabar / Code 39 have no check
 *    digit at all.
 *  - A real code held in view decodes identically on (almost)
 *    every attempt that can read it at all: all eight tested
 *    formats hit 12/12 plain frames.
 *
 * So a hit is only believed once the same (text + format) has
 * been decoded [requiredStreak] times — 3 for one-dimensional
 * formats (weakest structure, see above), 2 for
 * two-dimensional ones (they carry their own error-correction
 * structure and no texture fake was ever observed for them;
 * 2 only rules out a single-frame fluke), 3 for unknown
 * formats. Anything short of confirmation is invisible: no
 * result page, no history, no vibration or sound (feedback
 * lives downstream of the one call site this gates).
 *
 * The gaps between a candidate's hits matter as much as the
 * count (v1.0.100 — the first cut demanded strictly
 * consecutive frames, and the regression drill caught that
 * this can NEVER confirm codes only a sparse [DecodePlan]
 * attempt can read: a sideways barcode decodes only on
 * full-plan frames, a mirrored Data Matrix only on mirrored
 * frames). A gap counts toward the streak only when it sits
 * on a decode cadence — 1 frame (readable every frame), or a
 * multiple of [DecodePlan.FULL_PLAN_EVERY] (4, 8, … for the
 * rotated / centre-crop cadence, 16, 32, … for the mirrored
 * cadence, which is itself a multiple of 4) — and is at most
 * [MAX_GAP_FRAMES]. Any other gap (2, 3, 5, 6, 7, …) restarts
 * the count with that hit as a fresh sighting, and a hit for
 * different content replaces the candidate outright. Miss
 * frames change nothing; expiry is the gap arithmetic.
 *
 * Why not simply tolerate any gap up to some limit? Measured:
 * the perspective texture's fakes are NOT random content —
 * the texture's period maps to repeating digits, so the same
 * ITF fake ("33333333") recurred at irregular gaps of 6, 18,
 * 8 frames (four sightings inside 33 frames). A plain
 * 20-frame tolerance confirms that fake; the cadence rule
 * does not, because 6 and 18 are not cadence gaps. The full
 * 22-hit measured log is replayed through this tracker in
 * the tests and must never confirm.
 *
 * "Frames" here are decoded frames — frames that actually ran
 * the decoder, the same counting the [DecodePlan] cadence
 * uses; frames the power-save throttle skips never reach this
 * tracker, so gaps stay in decoder-frame units. Once a code
 * is confirmed, further hits keep passing through while they
 * stay on cadence (a real code held in front of the camera
 * behaved like that before this gate existed, and
 * de-duplication stays the [ScanDedupGate]'s job); a hit that
 * falls off cadence restarts the count like any other.
 *
 * Pure JVM, unit-testable with frame sequences.
 */
class ScanConfirmTracker {

    private var framesFed: Long = 0L
    private var candidateText: String? = null
    private var candidateFormat: String? = null
    private var streak: Int = 0
    private var lastHitFrame: Long = -1L

    /** Hits currently counted toward the candidate (tests/diagnostics). */
    val currentStreak: Int
        get() = streak

    /**
     * Feed one decoded frame's outcome — a hit, or null when
     * the frame decoded nothing. Returns the code to accept at
     * the exact moment it confirms (and on later frames while
     * the same code keeps hitting on cadence), otherwise null.
     */
    fun onFrame(hit: DecodedCode?): DecodedCode? {
        val now = framesFed++
        if (hit == null) return null
        if (hit.text == candidateText && hit.format == candidateFormat) {
            val gap = now - lastHitFrame
            streak = if (isCadenceGap(gap)) streak + 1 else 1
        } else {
            candidateText = hit.text
            candidateFormat = hit.format
            streak = 1
        }
        lastHitFrame = now
        return if (streak >= requiredStreak(hit.format)) hit else null
    }

    /** Camera rebound / page state changed: forget everything. */
    fun reset() {
        framesFed = 0L
        candidateText = null
        candidateFormat = null
        streak = 0
        lastHitFrame = -1L
    }

    companion object {
        /** Formats whose structure is one row of bars: weakest against textures. */
        private val ONE_DIMENSIONAL = setOf(
            "EAN_13", "EAN_8", "UPC_A", "UPC_E",
            "CODE_128", "CODE_39", "CODE_93", "ITF", "CODABAR",
            // GS1 DataBar (v1.0.173): a linear symbology family
            // (the stacked variants are two-row renderings of a
            // linear payload) — same texture-weak tier as every
            // other bar format, named explicitly rather than
            // left to the unknown-format default.
            "DATA_BAR", "DATA_BAR_EXPANDED", "DATA_BAR_LIMITED"
        )

        private val TWO_DIMENSIONAL = setOf(
            "QR_CODE", "MICRO_QR_CODE", "RMQR_CODE", "MAXICODE",
            "DATA_MATRIX", "AZTEC", "PDF_417",
            // The noise code (v1.0.109) is a 2D symbology whose
            // own validation chain (RS + magic + CRC, plus GCM
            // when encrypted) is stricter than a bare QR read;
            // the 2-hit tier is more than enough.
            "NOISE"
        )

        const val REQUIRED_1D = 3
        const val REQUIRED_2D = 2

        /**
         * Largest hit gap that can still belong to one
         * sighting: a mirrored-cadence code may miss three
         * whole 16-frame cycles and still be the same code
         * held in view; beyond this the count restarts.
         */
        const val MAX_GAP_FRAMES = 64L

        /** Hits a (text + format) needs before it is believed. */
        fun requiredStreak(format: String?): Int = when (format) {
            in TWO_DIMENSIONAL -> REQUIRED_2D
            in ONE_DIMENSIONAL -> REQUIRED_1D
            else -> REQUIRED_1D // unknown: take the stricter tier
        }

        /**
         * Whether [gapFrames] between two hits of one candidate
         * sits on a decode cadence: every frame (1), or the
         * full-plan cadence and its multiples — which include
         * the mirrored cadence (16 is a multiple of
         * [DecodePlan.FULL_PLAN_EVERY]).
         */
        fun isCadenceGap(gapFrames: Long): Boolean =
            gapFrames == 1L ||
                (gapFrames in 2..MAX_GAP_FRAMES &&
                    gapFrames % DecodePlan.FULL_PLAN_EVERY == 0L)
    }
}
