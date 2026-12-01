package com.tuxunqr.android

import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryMenuLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryMenuLogicTest {

    private fun entry(kind: String) = HistoryEntry(
        id = 1L,
        kind = kind,
        content = "x",
        format = "QR_CODE",
        timestamp = 0L
    )

    @Test
    fun scanEntryMenuHasNoRecreate() {
        val actions = HistoryMenuLogic.actionsFor(
            entry(HistoryEntry.KIND_SCAN), selectionMode = false
        )
        assertEquals(
            listOf(
                HistoryMenuLogic.Action.OPEN,
                HistoryMenuLogic.Action.COPY,
                HistoryMenuLogic.Action.SHARE,
                HistoryMenuLogic.Action.TOGGLE_FAVORITE,
                HistoryMenuLogic.Action.TOGGLE_PIN,
                HistoryMenuLogic.Action.DELETE
            ),
            actions
        )
    }

    @Test
    fun createEntryMenuAddsRecreateBeforeDelete() {
        val actions = HistoryMenuLogic.actionsFor(
            entry(HistoryEntry.KIND_CREATE), selectionMode = false
        )
        assertTrue(HistoryMenuLogic.Action.RECREATE in actions)
        assertEquals(
            HistoryMenuLogic.Action.DELETE, actions.last()
        )
        assertEquals(
            HistoryMenuLogic.Action.RECREATE,
            actions[actions.size - 2]
        )
    }

    @Test
    fun selectionModeHasNoMenu() {
        assertTrue(
            HistoryMenuLogic.actionsFor(
                entry(HistoryEntry.KIND_SCAN), selectionMode = true
            ).isEmpty()
        )
        assertTrue(
            HistoryMenuLogic.actionsFor(
                entry(HistoryEntry.KIND_CREATE), selectionMode = true
            ).isEmpty()
        )
    }

    @Test
    fun favoriteStateDoesNotChangeTheActionSet() {
        val plain = HistoryMenuLogic.actionsFor(
            entry(HistoryEntry.KIND_SCAN), selectionMode = false
        )
        val starred = HistoryMenuLogic.actionsFor(
            entry(HistoryEntry.KIND_SCAN).copy(favorite = true),
            selectionMode = false
        )
        assertEquals(plain, starred)
        assertFalse(plain.isEmpty())
    }
}
