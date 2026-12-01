package com.tuxunqr.android.data

/**
 * Which actions a history row's long-press menu offers. Decided in
 * one pure place so the row UI never grows its own branching:
 * multi-select mode has no menu at all (long-press there means
 * "toggle the checkbox"), and "再做一个" only exists for entries
 * the user created themselves.
 */
object HistoryMenuLogic {

    enum class Action {
        OPEN,
        COPY,
        SHARE,
        TOGGLE_FAVORITE,
        TOGGLE_PIN,
        RECREATE,
        DELETE
    }

    fun actionsFor(entry: HistoryEntry, selectionMode: Boolean): List<Action> {
        if (selectionMode) return emptyList()
        val actions = mutableListOf(
            Action.OPEN,
            Action.COPY,
            Action.SHARE,
            Action.TOGGLE_FAVORITE,
            Action.TOGGLE_PIN
        )
        if (entry.kind == HistoryEntry.KIND_CREATE) {
            actions += Action.RECREATE
        }
        actions += Action.DELETE
        return actions
    }
}
