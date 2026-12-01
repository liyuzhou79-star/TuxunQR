package com.tuxunqr.android.qr

/**
 * Rotating no-hit hints for the scan page (v1.0.127): while the
 * camera has produced no confirmed hit for a while, one plain
 * sentence at a time rotates under the viewfinder. Pure decision
 * only — the screen owns the clock and the rendering; this logic
 * never reads decode state and never feeds back into it, so the
 * cross-frame confirmation and the freeze state machine cannot
 * be disturbed by a hint appearing or rotating.
 *
 * Timing (fixed against the v1.0.117 bench): a normal analysis
 * frame decodes in ~31 ms and a full-plan frame in ~98 ms, so
 * [FIRST_AFTER_MS] of silence means hundreds of attempts have
 * already failed; even the power-save throttle's slowest tier
 * (1000 ms between decodes) fits 8 frames — including full-plan
 * frames — into that window. Hints therefore never nag a scan
 * that is merely slow, only one that is genuinely stuck.
 */
object ScanHintLogic {

    const val FIRST_AFTER_MS = 8_000L
    const val ROTATE_MS = 6_000L

    enum class Hint { DARK, CLOSER, NOISE, STEADY, GALLERY }

    /** The general rotation, in showing order. */
    val ROTATION: List<Hint> =
        listOf(Hint.CLOSER, Hint.NOISE, Hint.STEADY, Hint.GALLERY)

    /**
     * Which hint to show [waitedMs] after the page was entered or
     * the last confirmed hit, or null while it is still early.
     *
     * [darkApplicable] is the caller's verdict that the scene is
     * dark, the torch is off, a flash unit exists, automatic
     * torch is off and the dedicated low-light card (which has
     * its own torch button) is not already on screen. When it
     * holds, DARK outranks the rotation at any point: telling
     * the user to add light beats every generic tip.
     */
    fun hintAt(waitedMs: Long, darkApplicable: Boolean): Hint? {
        if (waitedMs < FIRST_AFTER_MS) return null
        if (darkApplicable) return Hint.DARK
        val slot = ((waitedMs - FIRST_AFTER_MS) / ROTATE_MS)
            .toInt() % ROTATION.size
        return ROTATION[slot]
    }

    /** The one plain sentence each hint renders as. */
    fun text(hint: Hint): String = when (hint) {
        Hint.DARK -> "太暗了，開手電筒看得更清"
        Hint.CLOSER -> "再靠近一點，讓碼佔滿取景框"
        Hint.NOISE -> "噪點碼要填滿取景框中央，穩住兩秒"
        Hint.STEADY -> "把手機拿穩，等它對上焦"
        Hint.GALLERY -> "圖裡的碼？點相冊圖標可以從照片導入"
    }
}
