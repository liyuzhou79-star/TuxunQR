package com.tuxunqr.android

import com.tuxunqr.android.qr.ScanMemoryLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.0.64: the scan page remembers continuous mode and the camera
 * choice across visits — and pointedly does NOT remember the
 * torch. The remembered/forgotten lists are pinned word for word
 * so a future toggle cannot sneak into the wrong list.
 */
class ScanMemoryLogicTest {

    @Test
    fun rememberedAndForgottenListsAreExactlyAsDesigned() {
        assertEquals(
            setOf("continuous", "frontCamera"),
            ScanMemoryLogic.REMEMBERED
        )
        assertEquals(setOf("torch"), ScanMemoryLogic.FORGOTTEN)
        // The torch must never be in the remembered list, and the
        // two lists never overlap.
        assertFalse(ScanMemoryLogic.KEY_TORCH in ScanMemoryLogic.REMEMBERED)
        assertTrue(
            ScanMemoryLogic.REMEMBERED.intersect(ScanMemoryLogic.FORGOTTEN)
                .isEmpty()
        )
    }

    @Test
    fun emptyStoreOpensWithTheLongStandingDefaults() {
        val state = ScanMemoryLogic.entryState(emptyMap())
        assertFalse(state.continuous)
        assertFalse(state.frontCamera)
        assertFalse(state.torchOn)
    }

    @Test
    fun storedTogglesAreRestoredOnEntry() {
        val state = ScanMemoryLogic.entryState(
            mapOf(
                ScanMemoryLogic.KEY_CONTINUOUS to true,
                ScanMemoryLogic.KEY_FRONT_CAMERA to true
            )
        )
        assertTrue(state.continuous)
        assertTrue(state.frontCamera)
        assertFalse(state.torchOn)
    }

    @Test
    fun aStoredTorchEntryIsStillOffOnEntry() {
        // Defensive: even if a torch value ever lands in the store,
        // the page must not open with the torch lit.
        val state = ScanMemoryLogic.entryState(
            mapOf(ScanMemoryLogic.KEY_TORCH to true)
        )
        assertFalse(state.torchOn)
    }

    @Test
    fun persistWritesExactlyTheRememberedKeys() {
        val write = ScanMemoryLogic.persist(continuous = true, frontCamera = false)
        assertEquals(ScanMemoryLogic.REMEMBERED, write.keys)
        assertEquals(true, write[ScanMemoryLogic.KEY_CONTINUOUS])
        assertEquals(false, write[ScanMemoryLogic.KEY_FRONT_CAMERA])
        assertFalse(write.containsKey(ScanMemoryLogic.KEY_TORCH))
        // And what persist writes is what entryState reads back.
        val restored = ScanMemoryLogic.entryState(write)
        assertTrue(restored.continuous)
        assertFalse(restored.frontCamera)
    }
}
