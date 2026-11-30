package com.tuxunqr.android

import com.tuxunqr.android.qr.AutoTorchLogic
import com.tuxunqr.android.qr.ViewfinderLogic
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanPolishTest {

    @Test
    fun viewfinderStepsMapToDp() {
        assertEquals(200, ViewfinderLogic.dpFor(ViewfinderLogic.SMALL))
        assertEquals(264, ViewfinderLogic.dpFor(ViewfinderLogic.MEDIUM))
        assertEquals(320, ViewfinderLogic.dpFor(ViewfinderLogic.LARGE))
        // The middle step is the size the scan page always had.
        assertEquals(264, ViewfinderLogic.dpFor(ViewfinderLogic.DEFAULT))
    }

    @Test
    fun viewfinderUnknownFallsBackToMedium() {
        assertEquals(264, ViewfinderLogic.dpFor(null))
        assertEquals(264, ViewfinderLogic.dpFor("HUGE"))
        assertEquals("MEDIUM", ViewfinderLogic.normalize(null))
        assertEquals("MEDIUM", ViewfinderLogic.normalize("huge"))
        assertEquals("SMALL", ViewfinderLogic.normalize("SMALL"))
        assertEquals("小", ViewfinderLogic.label("SMALL"))
        assertEquals("中", ViewfinderLogic.label("MEDIUM"))
        assertEquals("大", ViewfinderLogic.label("LARGE"))
    }

    @Test
    fun autoTorchTurnsOnInDarkAndOffWhenBright() {
        val logic = AutoTorchLogic()
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(false))
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
        // Already on: dark samples do not re-fire.
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(true))
        assertEquals(AutoTorchLogic.Action.TURN_OFF, logic.onSample(false))
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(false))
        // And it can come on again on the next dark stretch.
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
    }

    @Test
    fun autoTorchManualOffSuppressesUntilBrightOnce() {
        val logic = AutoTorchLogic()
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
        logic.onManualToggle(false) // user kills the automatic light
        // Still dark: it must stay off, not bounce straight back on.
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(true))
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(true))
        // One bright sample lifts the suppression…
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(false))
        // …and dark after that may light it again.
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
    }

    @Test
    fun autoTorchManualOnIsNeverAutoOff() {
        val logic = AutoTorchLogic()
        logic.onManualToggle(true) // user lit it by hand
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(true))
        // Bright light must not switch a manual torch off.
        assertEquals(AutoTorchLogic.Action.NONE, logic.onSample(false))
        // Turning a manual torch off suppresses nothing either.
        logic.onManualToggle(false)
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
    }

    @Test
    fun autoTorchResetClearsSuppression() {
        val logic = AutoTorchLogic()
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
        logic.onManualToggle(false)
        logic.reset()
        assertEquals(AutoTorchLogic.Action.TURN_ON, logic.onSample(true))
    }
}
