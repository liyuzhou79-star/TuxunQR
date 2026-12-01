package com.tuxunqr.android

import com.tuxunqr.android.qr.MultiPickLogic
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * v1.0.146: the one routing rule every single-picture entry
 * (gallery import, clipboard image, shared-in image) shares —
 * two or more codes in the picture means the user picks one on
 * the picture; at most one keeps the ordinary single-code
 * outcome. The full route table is pinned so no entry can
 * quietly drift back to first-code-only behaviour.
 */
class MultiPickLogicTest {

    @Test
    fun twoOrMoreCodesAlwaysPick() {
        for (count in listOf(2, 3, 5, 12)) {
            assertEquals(
                "count=$count with single",
                MultiPickLogic.Route.PICK,
                MultiPickLogic.route(count, singleFound = true)
            )
            assertEquals(
                "count=$count without single",
                MultiPickLogic.Route.PICK,
                MultiPickLogic.route(count, singleFound = false)
            )
        }
    }

    @Test
    fun oneCodeFollowsTheSingleChain() {
        assertEquals(
            MultiPickLogic.Route.SINGLE,
            MultiPickLogic.route(1, singleFound = true)
        )
        // The multi pass and the single chain can disagree (the
        // single chain also carries the noise-code fallback and
        // the 1D resample proof); a lone multi hit with no
        // single result is still "nothing the entry can open",
        // exactly as before the picker existed.
        assertEquals(
            MultiPickLogic.Route.NONE,
            MultiPickLogic.route(1, singleFound = false)
        )
    }

    @Test
    fun noCodesIsNoneEitherWay() {
        assertEquals(
            MultiPickLogic.Route.NONE,
            MultiPickLogic.route(0, singleFound = false)
        )
        // A single-chain hit the multi pass missed (noise code,
        // verified 1D) still opens as a single result.
        assertEquals(
            MultiPickLogic.Route.SINGLE,
            MultiPickLogic.route(0, singleFound = true)
        )
    }
}
