@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.data.LanguageLogic
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.SettingsRowCard
import com.tuxunqr.android.ui.components.settingsGroupBottomShape
import com.tuxunqr.android.ui.components.settingsGroupTopShape
import kotlinx.coroutines.launch

/**
 * Settings is a group hub (level 1). Each group opens its own page
 * (level 2); the scan-habits switches live one level deeper (level 3).
 * Groups follow what the settings actually belong to — nothing is
 * flat-listed on one long screen any more.
 */
@Composable
fun SettingsScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    themeLabel: String,
    onBack: () -> Unit,
    onScanGroup: () -> Unit,
    onCreateGroup: () -> Unit,
    onGeneralGroup: () -> Unit,
    onThemes: () -> Unit,
    onDataGroup: () -> Unit,
    onPermissions: () -> Unit,
    onAbout: () -> Unit
) {
    val lang = LocalAppLanguage.current

    /**
     * Classic settings hub (v1.0.268 and earlier): the Scaffold
     * block moved out of the SettingsScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicSettingsLayout() {
        Scaffold(topBar = { BackTopBar(tr("設置", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                GroupEntry(Icons.Filled.QrCodeScanner, tr("掃描", lang), tr("震動、提示音、反色識別、掃描習慣", lang), onScanGroup)
                GroupEntry(Icons.Filled.QrCode2, tr("製作", lang), tr("生成 QR 碼時的預設", lang), onCreateGroup)
                GroupEntry(Icons.Filled.Tune, tr("通用", lang), tr("打開 App 時先到哪一頁", lang), onGeneralGroup)
                GroupEntry(Icons.Filled.Palette, tr("外觀", lang), tr("主題，當前：%s", lang).format(themeLabel), onThemes)
                GroupEntry(Icons.Filled.History, tr("數據", lang), tr("歷史記錄、備份、導出、清空", lang), onDataGroup)
                GroupEntry(Icons.Filled.Lock, tr("權限", lang), tr("逐項看授權狀態", lang), onPermissions)
                GroupEntry(Icons.Filled.Info, tr("關於", lang), tr("版本與更新記錄", lang), onAbout)
            }
        }
    }

    /**
     * New settings hub (v1.0.269, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — seven group
     * entries, each with its icon, title, subtitle and arrow —
     * redrawn under MaterialExpressiveTheme with the expressive
     * motion scheme, emphasised titles, extra-large card shapes
     * and a staggered entrance. The colour scheme is the app's
     * own current four-theme palette, passed straight through.
     */
    @Composable
    fun ExpressiveSettingsLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("設置", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                ) {
                    ExpressiveSettingsEnter(0) {
                        GroupEntry(Icons.Filled.QrCodeScanner, tr("掃描", lang), tr("震動、提示音、反色識別、掃描習慣", lang), onScanGroup, expressive = true, shape = settingsGroupTopShape())
                    }
                    ExpressiveSettingsEnter(1) {
                        GroupEntry(Icons.Filled.QrCode2, tr("製作", lang), tr("生成 QR 碼時的預設", lang), onCreateGroup, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveSettingsEnter(2) {
                        GroupEntry(Icons.Filled.Tune, tr("通用", lang), tr("打開 App 時先到哪一頁", lang), onGeneralGroup, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveSettingsEnter(3) {
                        GroupEntry(Icons.Filled.Palette, tr("外觀", lang), tr("主題，當前：%s", lang).format(themeLabel), onThemes, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveSettingsEnter(4) {
                        GroupEntry(Icons.Filled.History, tr("數據", lang), tr("歷史記錄、備份、導出、清空", lang), onDataGroup, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveSettingsEnter(5) {
                        GroupEntry(Icons.Filled.Lock, tr("權限", lang), tr("逐項看授權狀態", lang), onPermissions, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveSettingsEnter(6) {
                        GroupEntry(Icons.Filled.Info, tr("關於", lang), tr("版本與更新記錄", lang), onAbout, expressive = true, shape = settingsGroupBottomShape())
                    }
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveSettingsLayout()
    } else {
        ClassicSettingsLayout()
    }
}

/**
 * Staggered entrance for one settings group entry (v1.0.269,
 * reworked v1.0.279 for the collapse): same look as before —
 * fade in plus a short rise, 300ms, 60ms more delay per block,
 * runs once when the settings page opens — but collapse-proof.
 * The v1.0.269 version drove the entrance through
 * AnimatedVisibility + MutableTransitionState, which folds to
 * zero height after a state change (.274 theme-page lesson,
 * .275 fix). This version lays the content out at full size
 * always and only animates drawing: an Animatable progress
 * drives alpha and a graphicsLayer rise, so even if the
 * animation re-runs the layout can only fade in again, never
 * collapse.
 */
@Composable
private fun ExpressiveSettingsEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

@Composable
private fun ExpressiveScanEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

@Composable
private fun ExpressiveScanHabitsEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

@Composable
private fun ExpressiveCreateEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

@Composable
private fun ExpressiveGeneralEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

@Composable
private fun ExpressiveDataEnter(
    index: Int,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

@Composable
private fun GroupEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    expressive: Boolean = false,
    shape: Shape? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        shape = shape ?: if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        ListItem(
            headlineContent = {
                Text(
                    title,
                    style = if (expressive) MaterialTheme.typography.titleMediumEmphasized
                    else MaterialTheme.typography.titleMedium
                )
            },
            supportingContent = { Text(subtitle) },
            leadingContent = { Icon(icon, contentDescription = null) },
            trailingContent = {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        )
    }
}

/** Level 2: everything about scanning behaviour. */
@Composable
fun SettingsScanScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    settings: SettingsStore,
    onBack: () -> Unit,
    onHabits: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var vibrate by remember { mutableStateOf(settings.vibrateOnScan) }
    var sound by remember { mutableStateOf(settings.soundOnScan) }
    var invert by remember { mutableStateOf(settings.invertScan) }
    var autoTorch by remember { mutableStateOf(settings.autoTorchOnLowLight) }
    var keepScreenOn by remember { mutableStateOf(settings.keepScreenOnScan) }
    var powerSave by remember { mutableStateOf(settings.powerSaveScan) }
    var viewfinder by remember {
        mutableStateOf(
            com.tuxunqr.android.qr.ViewfinderLogic.normalize(settings.viewfinderSize)
        )
    }

    @Composable
    fun ClassicScanLayout() {
        Scaffold(topBar = { BackTopBar(tr("掃描", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                SwitchRow(
                    title = tr("掃描成功震動", lang),
                    subtitle = tr("掃到碼時震一下，確認掃到了", lang),
                    checked = vibrate,
                    onCheckedChange = {
                        vibrate = it
                        settings.vibrateOnScan = it
                    }
                )
                SwitchRow(
                    title = tr("掃描成功提示音", lang),
                    subtitle = tr("掃到碼時響一聲提示音", lang),
                    checked = sound,
                    onCheckedChange = {
                        sound = it
                        settings.soundOnScan = it
                    }
                )
                SwitchRow(
                    title = tr("反色碼識別", lang),
                    subtitle = tr("黑底白字的反色碼也嘗試識別", lang),
                    checked = invert,
                    onCheckedChange = {
                        invert = it
                        settings.invertScan = it
                    }
                )
                SwitchRow(
                    title = tr("暗光自動開手電筒", lang),
                    subtitle = tr("太暗時自動開手電筒，變亮後自動關；手動開關的優先", lang),
                    checked = autoTorch,
                    onCheckedChange = {
                        autoTorch = it
                        settings.autoTorchOnLowLight = it
                    }
                )
                SwitchRow(
                    title = tr("掃描時保持屏幕常亮", lang),
                    subtitle = tr("在掃描頁時屏幕不會自動熄滅，離開掃描頁就恢復", lang),
                    checked = keepScreenOn,
                    onCheckedChange = {
                        keepScreenOn = it
                        settings.keepScreenOnScan = it
                    }
                )
                SwitchRow(
                    title = tr("節能掃描", lang),
                    subtitle = tr("長時間沒掃到碼時自動降低掃描頻率省電，掃到立刻恢復全速", lang),
                    checked = powerSave,
                    onCheckedChange = {
                        powerSave = it
                        settings.powerSaveScan = it
                    }
                )
                Text(
                    tr("取景框大小", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                com.tuxunqr.android.qr.ViewfinderLogic.STEPS.forEach { step ->
                    ListItem(
                        headlineContent = {
                            Text(tr("取景框 · ", lang) + com.tuxunqr.android.qr.ViewfinderLogic.label(step, lang))
                        },
                        supportingContent = {
                            Text(
                                when (step) {
                                    com.tuxunqr.android.qr.ViewfinderLogic.SMALL ->
                                        tr("框更小，近距離掃小碼更順手", lang)
                                    com.tuxunqr.android.qr.ViewfinderLogic.LARGE ->
                                        tr("框更大，大碼和遠一點的碼更好對準", lang)
                                    else -> tr("不大不小，平時用這個就好", lang)
                                }
                            )
                        },
                        leadingContent = {
                            // Accessibility (v1.0.243): same unnamed-radio
                            // gap as the export dialog — the button's own
                            // onClick kept it outside the row's merged
                            // semantics. The row now carries
                            // selectable(Role.RadioButton); the button is
                            // click-less, so one stop reads the option
                            // name plus "radio button, selected".
                            RadioButton(
                                selected = viewfinder == step,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = viewfinder == step,
                            role = Role.RadioButton
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            viewfinder = step
                            settings.viewfinderSize = step
                        }
                    )
                }
                ListItem(
                    headlineContent = { Text(tr("掃描習慣", lang)) },
                    supportingContent = { Text(tr("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重", lang)) },
                    leadingContent = { Icon(Icons.Filled.Tune, contentDescription = null) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onHabits()
                    }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    @Composable
    fun ExpressiveScanLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("掃描", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ExpressiveScanEnter(0) {
                        SwitchRow(
                            title = tr("掃描成功震動", lang),
                            subtitle = tr("掃到碼時震一下，確認掃到了", lang),
                            checked = vibrate,
                            onCheckedChange = {
                                vibrate = it
                                settings.vibrateOnScan = it
                            },
                            expressive = true,
                            shape = settingsGroupTopShape()
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanEnter(1) {
                        SwitchRow(
                            title = tr("掃描成功提示音", lang),
                            subtitle = tr("掃到碼時響一聲提示音", lang),
                            checked = sound,
                            onCheckedChange = {
                                sound = it
                                settings.soundOnScan = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanEnter(2) {
                        SwitchRow(
                            title = tr("反色碼識別", lang),
                            subtitle = tr("黑底白字的反色碼也嘗試識別", lang),
                            checked = invert,
                            onCheckedChange = {
                                invert = it
                                settings.invertScan = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanEnter(3) {
                        SwitchRow(
                            title = tr("暗光自動開手電筒", lang),
                            subtitle = tr("太暗時自動開手電筒，變亮後自動關；手動開關的優先", lang),
                            checked = autoTorch,
                            onCheckedChange = {
                                autoTorch = it
                                settings.autoTorchOnLowLight = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanEnter(4) {
                        SwitchRow(
                            title = tr("掃描時保持屏幕常亮", lang),
                            subtitle = tr("在掃描頁時屏幕不會自動熄滅，離開掃描頁就恢復", lang),
                            checked = keepScreenOn,
                            onCheckedChange = {
                                keepScreenOn = it
                                settings.keepScreenOnScan = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanEnter(5) {
                        SwitchRow(
                            title = tr("節能掃描", lang),
                            subtitle = tr("長時間沒掃到碼時自動降低掃描頻率省電，掃到立刻恢復全速", lang),
                            checked = powerSave,
                            onCheckedChange = {
                                powerSave = it
                                settings.powerSaveScan = it
                            },
                            expressive = true,
                            shape = settingsGroupBottomShape()
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveScanEnter(6) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                tr("取景框大小", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            com.tuxunqr.android.qr.ViewfinderLogic.STEPS.forEach { step ->
                                val rowShape = when (step) {
                                    com.tuxunqr.android.qr.ViewfinderLogic.SMALL -> settingsGroupTopShape()
                                    com.tuxunqr.android.qr.ViewfinderLogic.LARGE -> settingsGroupBottomShape()
                                    else -> MaterialTheme.shapes.small
                                }
                                SettingsRowCard(rowShape) {
                                    ListItem(
                                        headlineContent = {
                                            Text(tr("取景框 · ", lang) + com.tuxunqr.android.qr.ViewfinderLogic.label(step, lang))
                                        },
                                        supportingContent = {
                                            Text(
                                                when (step) {
                                                    com.tuxunqr.android.qr.ViewfinderLogic.SMALL ->
                                                        tr("框更小，近距離掃小碼更順手", lang)
                                                    com.tuxunqr.android.qr.ViewfinderLogic.LARGE ->
                                                        tr("框更大，大碼和遠一點的碼更好對準", lang)
                                                    else -> tr("不大不小，平時用這個就好", lang)
                                                }
                                            )
                                        },
                                        leadingContent = {
                                            // Accessibility (v1.0.243): same unnamed-radio
                                            // gap as the export dialog — the button's own
                                            // onClick kept it outside the row's merged
                                            // semantics. The row now carries
                                            // selectable(Role.RadioButton); the button is
                                            // click-less, so one stop reads the option
                                            // name plus "radio button, selected".
                                            RadioButton(
                                                selected = viewfinder == step,
                                                onClick = null
                                            )
                                        },
                                        modifier = Modifier.selectable(
                                            selected = viewfinder == step,
                                            role = Role.RadioButton
                                        ) {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            viewfinder = step
                                            settings.viewfinderSize = step
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveScanEnter(7) {
                        SettingsRowCard(MaterialTheme.shapes.extraLarge) {
                            ListItem(
                                headlineContent = { Text(tr("掃描習慣", lang)) },
                                supportingContent = { Text(tr("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重", lang)) },
                                leadingContent = { Icon(Icons.Filled.Tune, contentDescription = null) },
                                trailingContent = {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                },
                                modifier = Modifier.clickable {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    onHabits()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveScanLayout()
    } else {
        ClassicScanLayout()
    }
}

/** Level 3: the scan-habit switches. */
@Composable
fun SettingsScanHabitsScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    settings: SettingsStore,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var autoCopy by remember { mutableStateOf(settings.autoCopyOnScan) }
    var autoOpen by remember { mutableStateOf(settings.autoOpenUrlOnScan) }
    var autoOpenPayment by remember { mutableStateOf(settings.autoOpenPaymentCode) }
    var contSave by remember { mutableStateOf(settings.continuousAutoSave) }
    var dedupeOnce by remember { mutableStateOf(settings.continuousDedupeOnce) }

    @Composable
    fun ClassicScanHabitsLayout() {
        Scaffold(topBar = { BackTopBar(tr("掃描習慣", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                SwitchRow(
                    title = tr("掃到自動複製", lang),
                    subtitle = tr("掃到內容後自動放進剪貼板", lang),
                    checked = autoCopy,
                    onCheckedChange = {
                        autoCopy = it
                        settings.autoCopyOnScan = it
                    }
                )
                SwitchRow(
                    title = tr("掃到網址自動打開", lang),
                    subtitle = tr("掃到網址直接用瀏覽器打開，不進結果頁", lang),
                    checked = autoOpen,
                    onCheckedChange = {
                        autoOpen = it
                        settings.autoOpenUrlOnScan = it
                    }
                )
                SwitchRow(
                    title = tr("掃到支付碼自動打開", lang),
                    subtitle = tr("識別到微信、支付寶或雲閃付收款碼後，自動打開對應的 App 去付款；默認關，免得被假碼誘導自動跳到付款頁", lang),
                    checked = autoOpenPayment,
                    onCheckedChange = {
                        autoOpenPayment = it
                        settings.autoOpenPaymentCode = it
                    }
                )
                SwitchRow(
                    title = tr("連續模式自動保存", lang),
                    subtitle = tr("連續掃描時，每掃到一個就存進歷史", lang),
                    checked = contSave,
                    onCheckedChange = {
                        contSave = it
                        settings.continuousAutoSave = it
                    }
                )
                SwitchRow(
                    title = tr("同一條碼只記一次", lang),
                    subtitle = tr("連續掃描時，同一個碼在這一批裡只記第一條", lang),
                    checked = dedupeOnce,
                    onCheckedChange = {
                        dedupeOnce = it
                        settings.continuousDedupeOnce = it
                    }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    @Composable
    fun ExpressiveScanHabitsLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("掃描習慣", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ExpressiveScanHabitsEnter(0) {
                        SwitchRow(
                            title = tr("掃到自動複製", lang),
                            subtitle = tr("掃到內容後自動放進剪貼板", lang),
                            checked = autoCopy,
                            onCheckedChange = {
                                autoCopy = it
                                settings.autoCopyOnScan = it
                            },
                            expressive = true,
                            shape = settingsGroupTopShape()
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanHabitsEnter(1) {
                        SwitchRow(
                            title = tr("掃到網址自動打開", lang),
                            subtitle = tr("掃到網址直接用瀏覽器打開，不進結果頁", lang),
                            checked = autoOpen,
                            onCheckedChange = {
                                autoOpen = it
                                settings.autoOpenUrlOnScan = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanHabitsEnter(2) {
                        SwitchRow(
                            title = tr("掃到支付碼自動打開", lang),
                            subtitle = tr("識別到微信、支付寶或雲閃付收款碼後，自動打開對應的 App 去付款；默認關，免得被假碼誘導自動跳到付款頁", lang),
                            checked = autoOpenPayment,
                            onCheckedChange = {
                                autoOpenPayment = it
                                settings.autoOpenPaymentCode = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanHabitsEnter(3) {
                        SwitchRow(
                            title = tr("連續模式自動保存", lang),
                            subtitle = tr("連續掃描時，每掃到一個就存進歷史", lang),
                            checked = contSave,
                            onCheckedChange = {
                                contSave = it
                                settings.continuousAutoSave = it
                            },
                            expressive = true,
                            shape = MaterialTheme.shapes.small
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveScanHabitsEnter(4) {
                        SwitchRow(
                            title = tr("同一條碼只記一次", lang),
                            subtitle = tr("連續掃描時，同一個碼在這一批裡只記第一條", lang),
                            checked = dedupeOnce,
                            onCheckedChange = {
                                dedupeOnce = it
                                settings.continuousDedupeOnce = it
                            },
                            expressive = true,
                            shape = settingsGroupBottomShape()
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveScanHabitsLayout()
    } else {
        ClassicScanHabitsLayout()
    }
}

/** Level 2: create defaults. */
@Composable
fun SettingsCreateScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    settings: SettingsStore,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var ecLevel by remember { mutableStateOf(settings.defaultEcLevel) }

    @Composable
    fun ClassicCreateLayout() {
        Scaffold(topBar = { BackTopBar(tr("製作", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    tr("預設糾錯等級", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                Text(
                    tr("製作 QR 碼時默認用這個等級，製作頁裡也能臨時改。等級越高越耐遮擋，碼也越密。", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                listOf("L", "M", "Q", "H").forEach { level ->
                    ListItem(
                        headlineContent = { Text(tr("等級 %s", lang).format(level)) },
                        supportingContent = {
                            Text(
                                when (level) {
                                    "L" -> tr("約能修復 7% 損壞，碼最疏", lang)
                                    "M" -> tr("約能修復 15% 損壞，常用默認", lang)
                                    "Q" -> tr("約能修復 25% 損壞", lang)
                                    else -> tr("約能修復 30% 損壞，碼最密", lang)
                                }
                            )
                        },
                        leadingContent = {
                            // Accessibility (v1.0.243): radio-row fix,
                            // same as the viewfinder rows above.
                            RadioButton(
                                selected = ecLevel == level,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = ecLevel == level,
                            role = Role.RadioButton
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            ecLevel = level
                            settings.defaultEcLevel = level
                        }
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    @Composable
    fun ExpressiveCreateLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("製作", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ExpressiveCreateEnter(0) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                tr("預設糾錯等級", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                tr("製作 QR 碼時默認用這個等級，製作頁裡也能臨時改。等級越高越耐遮擋，碼也越密。", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ExpressiveCreateEnter(1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("L", "M", "Q", "H").forEach { level ->
                                val rowShape = when (level) {
                                    "L" -> settingsGroupTopShape()
                                    "H" -> settingsGroupBottomShape()
                                    else -> MaterialTheme.shapes.small
                                }
                                SettingsRowCard(rowShape) {
                                    ListItem(
                                        headlineContent = { Text(tr("等級 %s", lang).format(level)) },
                                        supportingContent = {
                                            Text(
                                                when (level) {
                                                    "L" -> tr("約能修復 7% 損壞，碼最疏", lang)
                                                    "M" -> tr("約能修復 15% 損壞，常用默認", lang)
                                                    "Q" -> tr("約能修復 25% 損壞", lang)
                                                    else -> tr("約能修復 30% 損壞，碼最密", lang)
                                                }
                                            )
                                        },
                                        leadingContent = {
                                            // Accessibility (v1.0.243): radio-row fix,
                                            // same as the viewfinder rows above.
                                            RadioButton(
                                                selected = ecLevel == level,
                                                onClick = null
                                            )
                                        },
                                        modifier = Modifier.selectable(
                                            selected = ecLevel == level,
                                            role = Role.RadioButton
                                        ) {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            ecLevel = level
                                            settings.defaultEcLevel = level
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveCreateLayout()
    } else {
        ClassicCreateLayout()
    }
}

/** Level 2: general behaviour — where opening the app lands. */
@Composable
fun SettingsGeneralScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    settings: SettingsStore,
    language: String,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var startDestination by remember {
        mutableStateOf(
            com.tuxunqr.android.data.StartDestinationLogic
                .preference(settings.startDestination)
        )
    }
    // Language (v1.0.203): follows the same radio-row shape as the
    // start-page group above; picking one applies at once.
    var languageChoice by remember {
        mutableStateOf(
            com.tuxunqr.android.data.LanguageLogic.normalize(language)
        )
    }

    @Composable
    fun ClassicGeneralLayout() {
        Scaffold(topBar = { BackTopBar(tr("通用", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    tr("打開 App 時", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                Text(
                    tr("下次打開 TuxunQR 先到哪一頁。第一次使用時的主題和權限步驟還是會先走完。", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                listOf(
                    com.tuxunqr.android.data.StartDestinationLogic.HOME to
                        (tr("主頁", lang) to tr("先到主頁", lang)),
                    com.tuxunqr.android.data.StartDestinationLogic.SCAN to
                        (tr("直接掃描", lang) to tr("打開就進掃描頁", lang))
                ).forEach { (value, texts) ->
                    ListItem(
                        headlineContent = { Text(texts.first) },
                        supportingContent = { Text(texts.second) },
                        leadingContent = {
                            // Accessibility (v1.0.243): radio-row fix,
                            // same as the viewfinder rows above.
                            RadioButton(
                                selected = startDestination == value,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = startDestination == value,
                            role = Role.RadioButton
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            startDestination = value
                            settings.startDestination = value
                        }
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    com.tuxunqr.android.data.tr("語言", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                Text(
                    com.tuxunqr.android.data.tr(
                        "語言會跟著系統走，也可以自己選一種，馬上生效。",
                        lang
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Text(
                    com.tuxunqr.android.data.tr(
                        "下次打開 App 也會記住你選的語言。",
                        lang
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                listOf(
                    com.tuxunqr.android.data.LanguageLogic.SYSTEM,
                    com.tuxunqr.android.data.LanguageLogic.SIMPLIFIED,
                    com.tuxunqr.android.data.LanguageLogic.TRADITIONAL,
                    com.tuxunqr.android.data.LanguageLogic.ENGLISH
                ).forEach { value ->
                    val label = when (value) {
                        com.tuxunqr.android.data.LanguageLogic.SIMPLIFIED ->
                            tr("簡體中文", lang)
                        com.tuxunqr.android.data.LanguageLogic.TRADITIONAL ->
                            tr("繁體中文", lang)
                        com.tuxunqr.android.data.LanguageLogic.ENGLISH ->
                            "English"
                        else -> tr("跟隨系統", lang)
                    }
                    ListItem(
                        headlineContent = {
                            Text(
                                com.tuxunqr.android.data.tr(label, lang)
                            )
                        },
                        leadingContent = {
                            // Accessibility (v1.0.243): radio-row fix,
                            // same as the viewfinder rows above.
                            RadioButton(
                                selected = languageChoice == value,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = languageChoice == value,
                            role = Role.RadioButton
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            languageChoice = value
                            onLanguageChange(value)
                        }
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    @Composable
    fun ExpressiveGeneralLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("通用", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ExpressiveGeneralEnter(0) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                tr("打開 App 時", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                tr("下次打開 TuxunQR 先到哪一頁。第一次使用時的主題和權限步驟還是會先走完。", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ExpressiveGeneralEnter(1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                com.tuxunqr.android.data.StartDestinationLogic.HOME to
                                    (tr("主頁", lang) to tr("先到主頁", lang)),
                                com.tuxunqr.android.data.StartDestinationLogic.SCAN to
                                    (tr("直接掃描", lang) to tr("打開就進掃描頁", lang))
                            ).forEach { (value, texts) ->
                                val rowShape = if (value == com.tuxunqr.android.data.StartDestinationLogic.HOME) settingsGroupTopShape() else settingsGroupBottomShape()
                                SettingsRowCard(rowShape) {
                                    ListItem(
                                        headlineContent = { Text(texts.first) },
                                        supportingContent = { Text(texts.second) },
                                        leadingContent = {
                                            // Accessibility (v1.0.243): radio-row fix,
                                            // same as the viewfinder rows above.
                                            RadioButton(
                                                selected = startDestination == value,
                                                onClick = null
                                            )
                                        },
                                        modifier = Modifier.selectable(
                                            selected = startDestination == value,
                                            role = Role.RadioButton
                                        ) {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            startDestination = value
                                            settings.startDestination = value
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveGeneralEnter(2) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                com.tuxunqr.android.data.tr("語言", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                com.tuxunqr.android.data.tr(
                                    "語言會跟著系統走，也可以自己選一種，馬上生效。",
                                    lang
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                com.tuxunqr.android.data.tr(
                                    "下次打開 App 也會記住你選的語言。",
                                    lang
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    ExpressiveGeneralEnter(3) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                com.tuxunqr.android.data.LanguageLogic.SYSTEM,
                                com.tuxunqr.android.data.LanguageLogic.SIMPLIFIED,
                                com.tuxunqr.android.data.LanguageLogic.TRADITIONAL,
                                com.tuxunqr.android.data.LanguageLogic.ENGLISH
                            ).forEach { value ->
                                val rowShape = when (value) {
                                    com.tuxunqr.android.data.LanguageLogic.SYSTEM -> settingsGroupTopShape()
                                    com.tuxunqr.android.data.LanguageLogic.ENGLISH -> settingsGroupBottomShape()
                                    else -> MaterialTheme.shapes.small
                                }
                                val label = when (value) {
                                    com.tuxunqr.android.data.LanguageLogic.SIMPLIFIED ->
                                        tr("簡體中文", lang)
                                    com.tuxunqr.android.data.LanguageLogic.TRADITIONAL ->
                                        tr("繁體中文", lang)
                                    com.tuxunqr.android.data.LanguageLogic.ENGLISH ->
                                        "English"
                                    else -> tr("跟隨系統", lang)
                                }
                                SettingsRowCard(rowShape) {
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                com.tuxunqr.android.data.tr(label, lang)
                                            )
                                        },
                                        leadingContent = {
                                            // Accessibility (v1.0.243): radio-row fix,
                                            // same as the viewfinder rows above.
                                            RadioButton(
                                                selected = languageChoice == value,
                                                onClick = null
                                            )
                                        },
                                        modifier = Modifier.selectable(
                                            selected = languageChoice == value,
                                            role = Role.RadioButton
                                        ) {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            languageChoice = value
                                            onLanguageChange(value)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveGeneralLayout()
    } else {
        ClassicGeneralLayout()
    }
}

/** Level 2: history data — open it, export from it, or clear it. */
@Composable
fun SettingsDataScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    historyCount: Int,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onClearHistory: () -> Unit,
    storageUsage: () -> com.tuxunqr.android.data.StorageLogic.Usage? = { null },
    onClearShareCache: () -> Long = { 0L },
    usageSummary: com.tuxunqr.android.data.UsageSummaryLogic.Summary? = null
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Real on-device numbers, read off the main thread on entry and
    // re-read after anything that changes them (clear cache/history).
    var usage by remember {
        mutableStateOf<com.tuxunqr.android.data.StorageLogic.Usage?>(null)
    }
    var refreshTick by remember { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(refreshTick) {
        usage = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                storageUsage()
            } catch (e: Exception) {
                null
            }
        }
    }

    @Composable
    fun ClassicDataLayout() {
        Scaffold(
            topBar = { BackTopBar(tr("數據", lang), onBack) },
            snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    tr("使用小結", lang),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                // Derived on-device from the history itself (see
                // UsageSummaryLogic); an empty history gets one
                // guidance row instead of a card full of zeroes.
                val summary = usageSummary
                if (summary != null) {
                    ListItem(
                        headlineContent = { Text(tr("累計掃描", lang)) },
                        supportingContent = { Text(tr("%s 條", lang).format(summary.scans)) },
                        leadingContent = {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                        }
                    )
                    ListItem(
                        headlineContent = { Text(tr("累計製作", lang)) },
                        supportingContent = { Text(tr("%s 條", lang).format(summary.creates)) },
                        leadingContent = {
                            Icon(Icons.Filled.QrCode2, contentDescription = null)
                        }
                    )
                    ListItem(
                        headlineContent = { Text(tr("收藏", lang)) },
                        supportingContent = { Text(tr("%s 條", lang).format(summary.favorites)) },
                        leadingContent = {
                            Icon(Icons.Filled.Star, contentDescription = null)
                        }
                    )
                    ListItem(
                        headlineContent = { Text(tr("使用天數", lang)) },
                        supportingContent = { Text(tr("第 %s 天", lang).format(summary.daysUsed)) },
                        leadingContent = {
                            Icon(Icons.Filled.DateRange, contentDescription = null)
                        }
                    )
                    if (summary.topScanFormat != null) {
                        ListItem(
                            headlineContent = { Text(tr("最常掃的格式", lang)) },
                            supportingContent = {
                                Text(
                                    com.tuxunqr.android.qr.FormatNames
                                        .displayName(summary.topScanFormat, lang) +
                                        tr(" · %s 條", lang).format(summary.topScanFormatCount)
                                )
                            },
                            leadingContent = {
                                Icon(Icons.Filled.QrCode, contentDescription = null)
                            }
                        )
                    }
                } else {
                    ListItem(
                        headlineContent = { Text(tr("還沒有記錄", lang)) },
                        supportingContent = {
                            Text(tr("掃過或做過之後，這裡會統計你的使用情況", lang))
                        },
                        leadingContent = {
                            Icon(Icons.Filled.History, contentDescription = null)
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    tr("本機數據", lang),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                val currentUsage = usage
                if (currentUsage != null) {
                    ListItem(
                        headlineContent = { Text(tr("歷史記錄", lang)) },
                        supportingContent = {
                            Text(
                                tr("%s 條 · ", lang).format(currentUsage.historyCount) +
                                    com.tuxunqr.android.data.StorageLogic
                                        .formatBytes(currentUsage.historyBytes)
                            )
                        },
                        leadingContent = { Icon(Icons.Filled.History, contentDescription = null) }
                    )
                    ListItem(
                        headlineContent = { Text(tr("製作模板", lang)) },
                        supportingContent = { Text(tr("%s 個", lang).format(currentUsage.templateCount)) },
                        leadingContent = { Icon(Icons.Filled.QrCode2, contentDescription = null) }
                    )
                    ListItem(
                        headlineContent = { Text(tr("製作草稿", lang)) },
                        supportingContent = {
                            Text(
                                com.tuxunqr.android.data.StorageLogic
                                    .formatBytes(currentUsage.draftBytes)
                            )
                        },
                        leadingContent = { Icon(Icons.Filled.EditNote, contentDescription = null) }
                    )
                    ListItem(
                        headlineContent = { Text(tr("分享緩存", lang)) },
                        supportingContent = {
                            Text(
                                com.tuxunqr.android.data.StorageLogic
                                    .formatBytes(currentUsage.shareCacheBytes) +
                                    tr("（分享圖片時留下的副本）", lang)
                            )
                        },
                        leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) }
                    )
                    ListItem(
                        headlineContent = { Text(tr("合計", lang)) },
                        supportingContent = {
                            Text(
                                com.tuxunqr.android.data.StorageLogic
                                    .formatBytes(currentUsage.totalBytes)
                            )
                        },
                        leadingContent = { Icon(Icons.Filled.Storage, contentDescription = null) }
                    )
                    ListItem(
                        headlineContent = { Text(tr("清理分享緩存", lang)) },
                        supportingContent = { Text(tr("只清分享留下的圖片副本，歷史、設置、模板都不動", lang)) },
                        leadingContent = {
                            Icon(Icons.Filled.CleaningServices, contentDescription = null)
                        },
                        modifier = Modifier.clickable(
                            enabled = currentUsage.shareCacheBytes > 0
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            scope.launch {
                                val freed = kotlinx.coroutines.withContext(
                                    kotlinx.coroutines.Dispatchers.IO
                                ) {
                                    try {
                                        onClearShareCache()
                                    } catch (e: Exception) {
                                        0L
                                    }
                                }
                                refreshTick++
                                snackbar.showSnackbar(
                                    tr("已清理分享緩存，騰出了 ", lang) +
                                        com.tuxunqr.android.data.StorageLogic
                                            .formatBytes(freed)
                                )
                            }
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
                ListItem(
                    headlineContent = { Text(tr("歷史記錄", lang)) },
                    supportingContent = { Text(tr("現在有 %s 條，備份、恢復、導出都在歷史頁裡", lang).format(historyCount)) },
                    leadingContent = { Icon(Icons.Filled.History, contentDescription = null) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    },
                    modifier = Modifier.clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onOpenHistory()
                    }
                )
                ListItem(
                    headlineContent = { Text(tr("清空歷史", lang)) },
                    supportingContent = { Text(tr("把掃描和製作的記錄全刪掉，刪了找不回來", lang)) },
                    leadingContent = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                    modifier = Modifier.clickable(enabled = historyCount > 0) {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        confirmClear = true
                    }
                )
                Spacer(Modifier.height(24.dp))
            }
        }
        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text(tr("清空全部記錄？", lang)) },
                text = { Text(tr("掃描和製作的歷史都會刪掉，刪了就找不回來了。", lang)) },
                confirmButton = {
                    Button(onClick = {
                        confirmClear = false
                        onClearHistory()
                        refreshTick++
                    }) { Text(tr("清空", lang)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) { Text(tr("取消", lang)) }
                }
            )
        }
    }

    @Composable
    fun ExpressiveDataLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(
                topBar = { BackTopBar(tr("數據", lang), onBack, expressive = true) },
                snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ExpressiveDataEnter(0) {
                        Text(
                            tr("使用小結", lang),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveDataEnter(1) {
                        // Derived on-device from the history itself (see
                        // UsageSummaryLogic); an empty history gets one
                        // guidance row instead of a card full of zeroes.
                        val summary = usageSummary
                        if (summary != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SettingsRowCard(settingsGroupTopShape()) {
                                    ListItem(
                                        headlineContent = { Text(tr("累計掃描", lang)) },
                                        supportingContent = { Text(tr("%s 條", lang).format(summary.scans)) },
                                        leadingContent = {
                                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                                        }
                                    )
                                }
                                SettingsRowCard(MaterialTheme.shapes.small) {
                                    ListItem(
                                        headlineContent = { Text(tr("累計製作", lang)) },
                                        supportingContent = { Text(tr("%s 條", lang).format(summary.creates)) },
                                        leadingContent = {
                                            Icon(Icons.Filled.QrCode2, contentDescription = null)
                                        }
                                    )
                                }
                                SettingsRowCard(MaterialTheme.shapes.small) {
                                    ListItem(
                                        headlineContent = { Text(tr("收藏", lang)) },
                                        supportingContent = { Text(tr("%s 條", lang).format(summary.favorites)) },
                                        leadingContent = {
                                            Icon(Icons.Filled.Star, contentDescription = null)
                                        }
                                    )
                                }
                                SettingsRowCard(if (summary.topScanFormat != null) MaterialTheme.shapes.small else settingsGroupBottomShape()) {
                                    ListItem(
                                        headlineContent = { Text(tr("使用天數", lang)) },
                                        supportingContent = { Text(tr("第 %s 天", lang).format(summary.daysUsed)) },
                                        leadingContent = {
                                            Icon(Icons.Filled.DateRange, contentDescription = null)
                                        }
                                    )
                                }
                                if (summary.topScanFormat != null) {
                                    SettingsRowCard(settingsGroupBottomShape()) {
                                        ListItem(
                                            headlineContent = { Text(tr("最常掃的格式", lang)) },
                                            supportingContent = {
                                                Text(
                                                    com.tuxunqr.android.qr.FormatNames
                                                        .displayName(summary.topScanFormat, lang) +
                                                        tr(" · %s 條", lang).format(summary.topScanFormatCount)
                                                )
                                            },
                                            leadingContent = {
                                                Icon(Icons.Filled.QrCode, contentDescription = null)
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            SettingsRowCard(MaterialTheme.shapes.extraLarge) {
                                ListItem(
                                    headlineContent = { Text(tr("還沒有記錄", lang)) },
                                    supportingContent = {
                                        Text(tr("掃過或做過之後，這裡會統計你的使用情況", lang))
                                    },
                                    leadingContent = {
                                        Icon(Icons.Filled.History, contentDescription = null)
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveDataEnter(2) {
                        Text(
                            tr("本機數據", lang),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveDataEnter(3) {
                        val currentUsage = usage
                        if (currentUsage != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SettingsRowCard(settingsGroupTopShape()) {
                                    ListItem(
                                        headlineContent = { Text(tr("歷史記錄", lang)) },
                                        supportingContent = {
                                            Text(
                                                tr("%s 條 · ", lang).format(currentUsage.historyCount) +
                                                    com.tuxunqr.android.data.StorageLogic
                                                        .formatBytes(currentUsage.historyBytes)
                                            )
                                        },
                                        leadingContent = { Icon(Icons.Filled.History, contentDescription = null) }
                                    )
                                }
                                SettingsRowCard(MaterialTheme.shapes.small) {
                                    ListItem(
                                        headlineContent = { Text(tr("製作模板", lang)) },
                                        supportingContent = { Text(tr("%s 個", lang).format(currentUsage.templateCount)) },
                                        leadingContent = { Icon(Icons.Filled.QrCode2, contentDescription = null) }
                                    )
                                }
                                SettingsRowCard(MaterialTheme.shapes.small) {
                                    ListItem(
                                        headlineContent = { Text(tr("製作草稿", lang)) },
                                        supportingContent = {
                                            Text(
                                                com.tuxunqr.android.data.StorageLogic
                                                    .formatBytes(currentUsage.draftBytes)
                                            )
                                        },
                                        leadingContent = { Icon(Icons.Filled.EditNote, contentDescription = null) }
                                    )
                                }
                                SettingsRowCard(MaterialTheme.shapes.small) {
                                    ListItem(
                                        headlineContent = { Text(tr("分享緩存", lang)) },
                                        supportingContent = {
                                            Text(
                                                com.tuxunqr.android.data.StorageLogic
                                                    .formatBytes(currentUsage.shareCacheBytes) +
                                                    tr("（分享圖片時留下的副本）", lang)
                                            )
                                        },
                                        leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) }
                                    )
                                }
                                SettingsRowCard(MaterialTheme.shapes.small) {
                                    ListItem(
                                        headlineContent = { Text(tr("合計", lang)) },
                                        supportingContent = {
                                            Text(
                                                com.tuxunqr.android.data.StorageLogic
                                                    .formatBytes(currentUsage.totalBytes)
                                            )
                                        },
                                        leadingContent = { Icon(Icons.Filled.Storage, contentDescription = null) }
                                    )
                                }
                                SettingsRowCard(settingsGroupBottomShape()) {
                                    ListItem(
                                        headlineContent = { Text(tr("清理分享緩存", lang)) },
                                        supportingContent = { Text(tr("只清分享留下的圖片副本，歷史、設置、模板都不動", lang)) },
                                        leadingContent = {
                                            Icon(Icons.Filled.CleaningServices, contentDescription = null)
                                        },
                                        modifier = Modifier.clickable(
                                            enabled = currentUsage.shareCacheBytes > 0
                                        ) {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            scope.launch {
                                                val freed = kotlinx.coroutines.withContext(
                                                    kotlinx.coroutines.Dispatchers.IO
                                                ) {
                                                    try {
                                                        onClearShareCache()
                                                    } catch (e: Exception) {
                                                        0L
                                                    }
                                                }
                                                refreshTick++
                                                snackbar.showSnackbar(
                                                    tr("已清理分享緩存，騰出了 ", lang) +
                                                        com.tuxunqr.android.data.StorageLogic
                                                            .formatBytes(freed)
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveDataEnter(4) {
                        SettingsRowCard(settingsGroupTopShape()) {
                            ListItem(
                                headlineContent = { Text(tr("歷史記錄", lang)) },
                                supportingContent = { Text(tr("現在有 %s 條，備份、恢復、導出都在歷史頁裡", lang).format(historyCount)) },
                                leadingContent = { Icon(Icons.Filled.History, contentDescription = null) },
                                trailingContent = {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                },
                                modifier = Modifier.clickable {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    onOpenHistory()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    ExpressiveDataEnter(5) {
                        SettingsRowCard(settingsGroupBottomShape()) {
                            ListItem(
                                headlineContent = { Text(tr("清空歷史", lang)) },
                                supportingContent = { Text(tr("把掃描和製作的記錄全刪掉，刪了找不回來", lang)) },
                                leadingContent = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                                modifier = Modifier.clickable(enabled = historyCount > 0) {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    confirmClear = true
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            if (confirmClear) {
                AlertDialog(
                    onDismissRequest = { confirmClear = false },
                    shape = MaterialTheme.shapes.extraLarge,
                    title = { Text(tr("清空全部記錄？", lang), style = MaterialTheme.typography.titleLargeEmphasized) },
                    text = { Text(tr("掃描和製作的歷史都會刪掉，刪了就找不回來了。", lang)) },
                    confirmButton = {
                        Button(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {
                            confirmClear = false
                            onClearHistory()
                            refreshTick++
                        }) { Text(tr("清空", lang)) }
                    },
                    dismissButton = {
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = { confirmClear = false }) { Text(tr("取消", lang)) }
                    }
                )
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveDataLayout()
    } else {
        ClassicDataLayout()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    expressive: Boolean = false,
    shape: Shape? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // The one switch row behind every settings toggle: the flip
    // gets its tap feedback here, whichever control was touched
    // (v1.0.103 audit).
    // Accessibility (v1.0.243): the Switch carried its own
    // onCheckedChange, so it stayed outside the row's merged
    // semantics and TalkBack announced a bare "switch, on/off"
    // with no name — the same unnamed-control gap as the radio
    // rows. The row now carries toggleable(Role.Switch) and the
    // Switch itself is click-less, so one stop reads the title,
    // subtitle and switch state together.
    val flip = { now: Boolean ->
        com.tuxunqr.android.util.Feedback.lightTap(context)
        onCheckedChange(now)
    }
    // Group card (v1.0.317): the row itself stays a bare
    // ListItem; the expressive layouts pass a position shape
    // and the row gathers into its group card, the classic
    // layouts pass nothing and keep the bare row.
    @Composable
    fun row() {
        ListItem(
            headlineContent = {
                Text(
                    title,
                    style = if (expressive) MaterialTheme.typography.bodyLargeEmphasized
                    else MaterialTheme.typography.bodyLarge
                )
            },
            supportingContent = { Text(subtitle) },
            trailingContent = {
                Switch(checked = checked, onCheckedChange = null)
            },
            modifier = Modifier.toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = flip
            )
        )
    }
    if (expressive && shape != null) {
        SettingsRowCard(shape) { row() }
    } else {
        row()
    }
}
