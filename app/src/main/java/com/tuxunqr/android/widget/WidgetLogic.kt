package com.tuxunqr.android.widget

/**
 * Where a widget tap should land. The target strings are the same
 * ones launcher shortcuts use and MainActivity forwards into
 * NavTargetBus ("scan" / "create") — one vocabulary everywhere, so
 * a typo here is caught by the unit test instead of a dead widget.
 */
object WidgetLogic {

    const val TARGET_SCAN = "scan"
    const val TARGET_CREATE = "create"

    enum class Zone { SCAN, CREATE }

    fun targetFor(zone: Zone): String = when (zone) {
        Zone.SCAN -> TARGET_SCAN
        Zone.CREATE -> TARGET_CREATE
    }
}
