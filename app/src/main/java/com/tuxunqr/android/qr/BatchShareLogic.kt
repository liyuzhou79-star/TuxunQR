package com.tuxunqr.android.qr

/**
 * The share plan for a whole batch of generated codes. Pure JVM:
 * whether a batch can be shared at all, and the cache file names
 * its images ride out under. Names live in the same family as the
 * single-image share (`tuxunqr-<millis>.png` in Actions.shareBitmap)
 * with a 1-based sequence suffix, all inside cacheDir/shared so
 * the data page's share-cache cleanup covers them too.
 */
object BatchShareLogic {

    fun canShare(okCount: Int): Boolean = okCount > 0

    /** One cache file name per image; empty when there is nothing. */
    fun fileNames(count: Int, nowMs: Long): List<String> =
        if (count <= 0) {
            emptyList()
        } else {
            (1..count).map { "tuxunqr-$nowMs-$it.png" }
        }
}
