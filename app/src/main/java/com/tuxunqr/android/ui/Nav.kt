package com.tuxunqr.android.ui

import com.tuxunqr.android.qr.ScanContent

/** The whole app is one activity; this is its screen stack model. */
sealed interface Screen {
    data object ThemePick : Screen
    data object Home : Screen
    data object Scan : Screen
    data class Result(val content: ScanContent) : Screen
    data object Create : Screen
    data class QrView(val text: String) : Screen
    data object More : Screen
    data object History : Screen
    data object Themes : Screen
    data object Settings : Screen
    data object About : Screen
}
