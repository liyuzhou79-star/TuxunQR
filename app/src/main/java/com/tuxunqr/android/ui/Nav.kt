package com.tuxunqr.android.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tuxunqr.android.qr.ScanContent

/** The whole app is one activity; this is its screen stack model. */
sealed interface Screen {
    data object ThemePick : Screen
    data object PermissionsIntro : Screen
    data object Home : Screen
    data object Scan : Screen
    data class Result(
        val content: ScanContent,
        val format: String? = null,
        /** The history entry this result belongs to, when one was
         *  recorded; the note section only exists with an entry. */
        val entryId: Long? = null,
        /** Decoder metadata of the just-finished decode (v1.0.85);
         *  only fresh decodes carry it — results reopened from
         *  history leave it empty and show no scan-info section. */
        val metadata: Map<String, String> = emptyMap(),
        /** True when this result came straight from a decode (scan
         *  or import), false when reopened from history. Gates the
         *  payment auto-open (v1.0.105): reopening an old payment
         *  code must never jump anywhere by itself. */
        val freshDecode: Boolean = false
    ) : Screen
    data class Create(
        val prefill: String? = null,
        val draftOverride: com.tuxunqr.android.data.CreateDraft? = null
    ) : Screen
    data class QrView(
        val text: String,
        val format: String? = "QR_CODE",
        /** Same note wiring as [Result]. */
        val entryId: Long? = null
    ) : Screen
    data object More : Screen
    data object FeatureGuide : Screen
    data object History : Screen
    data object Themes : Screen
    data object Settings : Screen
    data object SettingsScan : Screen
    data object SettingsScanHabits : Screen
    data object SettingsCreate : Screen
    data object SettingsGeneral : Screen
    data object SettingsData : Screen
    data object SettingsPermissions : Screen
    data object About : Screen
    data object Faq : Screen
}

/**
 * One-shot navigation requests from outside Compose: launcher
 * shortcuts ("scan" / "create") land here via MainActivity.
 */
object NavTargetBus {
    var target by mutableStateOf<String?>(null)
}

/**
 * One-shot in-app navigation requests between screens: the More
 * page's "我的收藏" shortcut arms [favoritesRequest] right before
 * navigating to the history page, which consumes it once when it
 * first composes and preselects its favourites filter; the home
 * page's today card arms [todayRequest] the same way to preselect
 * the today time range. The two flags are independent — arming
 * one never leaks into the other. Nothing here is permanent
 * screen state — entering history from anywhere else finds the
 * flags already cleared.
 */
object HistoryNavBus {
    val favoritesRequest = com.tuxunqr.android.data.OneShotFlag()
    val todayRequest = com.tuxunqr.android.data.OneShotFlag()
}

/**
 * One-shot payloads from system shares (ACTION_SEND): an image Uri
 * string to recognise, or plain text to prefill the create page.
 * MainActivity fills these; TuxunQRApp consumes and clears them.
 * The image Uri is read through the temporary grant the sending
 * app issued with the share — no storage permission is involved.
 */
object ShareBus {
    var imageUri by mutableStateOf<String?>(null)
    var text by mutableStateOf<String?>(null)
}

/**
 * Volume-key torch control (v1.0.66): the scan page registers
 * itself here while it is composed, and MainActivity's onKeyDown
 * consults these plain vars synchronously (no Compose state —
 * a key event must be answered on the spot, not after a
 * recomposition). The toggle callback routes through the scan
 * page's own manualTorch, so a key press behaves exactly like
 * the on-screen button, automatic-torch bookkeeping included.
 * Leaving the scan page clears all three fields.
 */
object ScanTorchKeyBus {
    var onScanPage: Boolean = false
    var hasFlashUnit: Boolean = false
    var toggleTorch: (() -> Unit)? = null
}
