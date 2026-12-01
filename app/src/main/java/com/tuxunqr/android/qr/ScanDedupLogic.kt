package com.tuxunqr.android.qr

/**
 * Continuous-scan de-duplication gate (v1.0.75): the single
 * place that decides whether one more hit of a code joins the
 * current batch.
 *
 * Two modes, picked by the「同一條碼只記一次」scan habit:
 *  - Off (the default, and the behaviour the app has always
 *    had): only the [BatchDeduper] 3-second window applies —
 *    the same code held in front of the camera does not fill
 *    the batch, but scanning it again after the window records
 *    it again.
 *  - On: within this batch's lifetime a payload (text + format)
 *    is recorded exactly once, however it arrives — camera or
 *    gallery import share the same seen-set — and later hits
 *    are skipped and counted in [skippedOnceCount] so the batch
 *    bar can say how many duplicates were dropped.
 *
 * The seen-set clears exactly where the old deduper was reset:
 * finishing or discarding the batch, or switching continuous
 * mode off. Deleting one batch row by hand does NOT free its
 * code (a mistaken delete must not let the same code flood
 * back in); ending the batch or re-entering the page does.
 *
 * Pure JVM, unit-testable with a fake clock.
 */
class ScanDedupGate(private val dedupeOnce: Boolean) {

    private val window = BatchDeduper()
    private val seenOnce = HashSet<String>()

    /** Duplicates dropped in dedupe-once mode (window-mode
     *  anti-jitter drops stay silent, as they always have). */
    var skippedOnceCount: Int = 0
        private set

    /** Distinct payloads in the dedupe-once seen-set
     *  (tests/diagnostics; always 0 in window mode). */
    val seenOnceCount: Int
        get() = seenOnce.size

    /** Keys tracked by the window-mode deduper (tests/diagnostics). */
    val windowTrackedCount: Int
        get() = window.trackedCount

    private fun key(text: String, format: String?): String = "$format|$text"

    /** Camera path: should this decoded hit join the batch? */
    fun shouldRecord(text: String, format: String?, nowMs: Long): Boolean {
        if (dedupeOnce) {
            if (!seenOnce.add(key(text, format))) {
                skippedOnceCount++
                return false
            }
            return true
        }
        return window.tryRecord(text, format, nowMs)
    }

    /**
     * Gallery-import path. In dedupe-once mode it shares the
     * camera's seen-set. In window mode it keeps the historical
     * behaviour word for word: the window is still marked (so a
     * camera hit of the same code inside 3 s stays deduped,
     * exactly as before) but the verdict is not applied —
     * duplicates inside one import are [GalleryImportLogic]'s
     * job, and re-importing on purpose always lands.
     */
    fun shouldRecordImport(text: String, format: String?, nowMs: Long): Boolean {
        if (dedupeOnce) {
            if (!seenOnce.add(key(text, format))) {
                skippedOnceCount++
                return false
            }
            return true
        }
        window.tryRecord(text, format, nowMs)
        return true
    }

    /** Batch finished / discarded / continuous switched off. */
    fun reset() {
        window.reset()
        seenOnce.clear()
        skippedOnceCount = 0
    }
}
