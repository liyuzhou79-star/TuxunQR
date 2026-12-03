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
 *
 * Rotation content (aligned in v1.0.136 against the batch-44
 * degradation drills, which measured what actually defeats the
 * decoder): moire on photographed screens is the number-one
 * killer, glare is the noise code's only screen failure, a
 * strong keystone angle has a hard cliff, and shadow/creases
 * are print's weak side — so after the framing hint, the
 * rotation leads with exactly those four causes, each with
 * the user-side move that undoes it (tilt, step back, square
 * up, flatten the paper). The decode-side rescues for the same
 * causes live in QrCodec's extra looks; the hints cover what
 * only the user's hands can fix.
 */
object ScanHintLogic {

    const val FIRST_AFTER_MS = 8_000L
    const val ROTATE_MS = 6_000L

    enum class Hint { CLOSER, SCREEN, GLARE, ANGLE, PAPER, NOISE, STEADY, GALLERY }

    /** The general rotation, in showing order. */
    val ROTATION: List<Hint> = listOf(
        Hint.CLOSER, Hint.SCREEN, Hint.GLARE, Hint.ANGLE,
        Hint.PAPER, Hint.NOISE, Hint.STEADY, Hint.GALLERY
    )

    /**
     * Which hint to show [waitedMs] after the page was entered or
     * the last confirmed hit, or null while it is still early.
     *
     * There used to be a ninth, DARK, hint that outranked the
     * rotation in a dark scene — removed in v1.0.215, because
     * its call-site condition could never hold: the caller only
     * counted a scene as dark-applicable when the dedicated
     * low-light card was not showing, and that card shows under
     * exactly the same dark conditions, so the conjunction was
     * always false and DARK never fired. The low-light card
     * (with its own torch button, shown the moment the scene
     * goes dark) is the dark signal; this rotation only covers
     * what the card does not say.
     */
    fun hintAt(waitedMs: Long): Hint? {
        if (waitedMs < FIRST_AFTER_MS) return null
        val slot = ((waitedMs - FIRST_AFTER_MS) / ROTATE_MS)
            .toInt() % ROTATION.size
        return ROTATION[slot]
    }

    /** The one plain sentence each hint renders as. */
    fun text(hint: Hint): String = when (hint) {
        Hint.CLOSER -> "再靠近一點，讓碼佔滿取景框"
        Hint.SCREEN -> "拍屏幕上的碼有波紋時，稍微傾斜手機或離遠一點"
        Hint.GLARE -> "有反光亮斑時，傾斜一下手機避開它"
        Hint.ANGLE -> "盡量正對著碼，拍得太斜會認不出"
        Hint.PAPER -> "紙上的碼有陰影或折痕時，把紙展平、避開陰影"
        Hint.NOISE -> "噪點碼要填滿取景框中央，避開陰影和折痕，穩住兩秒"
        Hint.STEADY -> "把手機拿穩，等它對上焦"
        Hint.GALLERY -> "圖裡的碼？點相冊圖標可以從照片導入"
    }
}
