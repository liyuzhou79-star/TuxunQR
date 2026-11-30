package com.tuxunqr.android.data

/**
 * A one-shot request flag: [request] arms it, the next [consume]
 * returns true exactly once and disarms it. Used for navigation
 * requests that must not become permanent screen state — e.g.
 * "open the history page with the favourites filter preselected"
 * from the More page's favourites shortcut. Arming it twice still
 * only buys one consumption. Pure JVM and unit-testable.
 */
class OneShotFlag {

    private var pending = false

    fun request() {
        pending = true
    }

    /** True once if a request was pending; always disarms. */
    fun consume(): Boolean {
        val was = pending
        pending = false
        return was
    }

    fun isPending(): Boolean = pending
}
