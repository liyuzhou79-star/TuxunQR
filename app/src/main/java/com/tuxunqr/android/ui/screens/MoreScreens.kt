@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.BuildConfig
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.ThemeCard
import com.tuxunqr.android.ui.components.SettingsRowCard
import com.tuxunqr.android.ui.components.settingsGroupBottomShape
import com.tuxunqr.android.ui.components.settingsGroupTopShape

/** 更多功能: level-1 entries into history / settings / about. */
@Composable
fun MoreScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    onBack: () -> Unit,
    onGuide: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    favoritesCount: Int = 0,
    onFavorites: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current

    /**
     * Classic more page (v1.0.271 and earlier): the Scaffold
     * block moved out of the MoreScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicMoreLayout() {
        Scaffold(topBar = { BackTopBar(tr("更多功能", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreEntry(Icons.Filled.Apps, tr("功能導覽", lang), tr("主要功能都在這裡，能直達的點一下就過去", lang), onGuide)
                MoreEntry(Icons.Filled.History, tr("歷史記錄", lang), tr("掃過和做過的都在這裡，可搜、可刪、可導出", lang), onHistory)
                MoreEntry(
                    Icons.Filled.Star,
                    tr("我的收藏", lang),
                    if (favoritesCount > 0) {
                        tr("收藏的 %s 條都在這裡", lang).format(favoritesCount)
                    } else {
                        tr("還沒有收藏，點歷史記錄裡的星標就能收進來", lang)
                    },
                    onFavorites
                )
                MoreEntry(Icons.Filled.Settings, tr("設置", lang), tr("通用、掃描、製作、外觀、數據、權限、關於，都分好組了", lang), onSettings)
                MoreEntry(Icons.Filled.Info, tr("關於", lang), tr("版本與更新記錄", lang), onAbout)
            }
        }
    }

    /**
     * New more page (v1.0.272, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — five entries,
     * each with its icon, title, subtitle and arrow — redrawn
     * under MaterialExpressiveTheme with the expressive motion
     * scheme, emphasised titles, extra-large card shapes and a
     * staggered entrance. The colour scheme is the app's own
     * current four-theme palette, passed straight through.
     * This page has no Button / TextButton at all (the entries
     * are Card onClick), so there is no shapes() call to make.
     */
    @Composable
    fun ExpressiveMoreLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("更多功能", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExpressiveMoreEnter(0) {
                        MoreEntry(Icons.Filled.Apps, tr("功能導覽", lang), tr("主要功能都在這裡，能直達的點一下就過去", lang), onGuide, expressive = true, shape = settingsGroupTopShape())
                    }
                    ExpressiveMoreEnter(1) {
                        MoreEntry(Icons.Filled.History, tr("歷史記錄", lang), tr("掃過和做過的都在這裡，可搜、可刪、可導出", lang), onHistory, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveMoreEnter(2) {
                        MoreEntry(
                            Icons.Filled.Star,
                            tr("我的收藏", lang),
                            if (favoritesCount > 0) {
                                tr("收藏的 %s 條都在這裡", lang).format(favoritesCount)
                            } else {
                                tr("還沒有收藏，點歷史記錄裡的星標就能收進來", lang)
                            },
                            onFavorites,
                            expressive = true, shape = MaterialTheme.shapes.small
                        )
                    }
                    ExpressiveMoreEnter(3) {
                        MoreEntry(Icons.Filled.Settings, tr("設置", lang), tr("通用、掃描、製作、外觀、數據、權限、關於，都分好組了", lang), onSettings, expressive = true, shape = MaterialTheme.shapes.small)
                    }
                    ExpressiveMoreEnter(4) {
                        MoreEntry(Icons.Filled.Info, tr("關於", lang), tr("版本與更新記錄", lang), onAbout, expressive = true, shape = settingsGroupBottomShape())
                    }
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveMoreLayout()
    } else {
        ClassicMoreLayout()
    }
}

/**
 * Staggered entrance for one more-page entry (v1.0.272, reworked
 * v1.0.279 for the collapse): same look as before — fade in plus
 * a short rise, 300ms, 60ms more delay per block, runs once when
 * the more page opens — but collapse-proof. The v1.0.272 version
 * drove the entrance through AnimatedVisibility +
 * MutableTransitionState, which folds to zero height after a state
 * change (.274 theme-page lesson, .275 fix). This version lays the
 * content out at full size always and only animates drawing: an
 * Animatable progress drives alpha and a graphicsLayer rise, so
 * even if the animation re-runs the layout can only fade in again,
 * never collapse.
 */
@Composable
private fun ExpressiveMoreEnter(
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
private fun MoreEntry(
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

/** Theme picker (also used after the first-launch preselect). */
@Composable
fun ThemesScreen(
    current: ThemeChoice,
    onPick: (ThemeChoice) -> Unit,
    onBack: () -> Unit,
    appearanceMode: String =
        com.tuxunqr.android.data.AppearanceLogic.SYSTEM,
    onAppearanceMode: (String) -> Unit = {},
    uiStyle: com.tuxunqr.android.data.UiStyle =
        com.tuxunqr.android.data.UiStyle.EXPRESSIVE,
    onUiStyle: (com.tuxunqr.android.data.UiStyle) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current

    /**
     * Classic theme page (v1.0.273 and earlier): the Scaffold
     * block moved out of the ThemesScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicThemesLayout() {
        Scaffold(topBar = { BackTopBar(tr("主題", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text(
                    tr("點一下就換，整個 App 立刻跟著變。", lang),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                // Appearance mode (v1.0.67): follow the system, or
                // pin light / dark. Same radio-row shape as the
                // settings pages; a tap applies at once.
                Text(
                    tr("外觀模式", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                listOf(
                    com.tuxunqr.android.data.AppearanceLogic.SYSTEM to
                        (tr("跟隨系統", lang) to tr("跟著手機的深色模式走", lang)),
                    com.tuxunqr.android.data.AppearanceLogic.LIGHT to
                        (tr("淺色", lang) to tr("一直用淺色", lang)),
                    com.tuxunqr.android.data.AppearanceLogic.DARK to
                        (tr("深色", lang) to tr("一直用深色", lang))
                ).forEach { (value, texts) ->
                    ListItem(
                        headlineContent = { Text(texts.first) },
                        supportingContent = { Text(texts.second) },
                        leadingContent = {
                            // Accessibility (v1.0.243): the button's own
                            // onClick kept it a separate unnamed node
                            // ("radio button, selected"); the row now
                            // carries selectable(Role.RadioButton) and
                            // the button is click-less, so one stop
                            // reads "label, radio button, selected".
                            RadioButton(
                                selected = appearanceMode == value,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = appearanceMode == value,
                            role = Role.RadioButton
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            onAppearanceMode(value)
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
                // Interface style (v1.0.266): classic home page or
                // the new Material 3 Expressive home page. Same
                // radio-row shape as the appearance mode above; a tap
                // applies at once, no restart.
                Text(
                    tr("界面風格", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                listOf(
                    com.tuxunqr.android.data.UiStyle.EXPRESSIVE to
                        (tr("最新 M3E", lang) to tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", lang)),
                    com.tuxunqr.android.data.UiStyle.CLASSIC to
                        (tr("經典 UI", lang) to tr("原來的首頁與配色，行為不變", lang))
                ).forEach { (value, texts) ->
                    ListItem(
                        headlineContent = { Text(texts.first) },
                        supportingContent = { Text(texts.second) },
                        leadingContent = {
                            RadioButton(
                                selected = uiStyle == value,
                                onClick = null
                            )
                        },
                        modifier = Modifier.selectable(
                            selected = uiStyle == value,
                            role = Role.RadioButton
                        ) {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            onUiStyle(value)
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    tr("主題色", lang),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                val choices = ThemeChoice.entries
                for (rowStart in choices.indices step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ThemeCard(
                            choice = choices[rowStart],
                            selected = current == choices[rowStart],
                            onClick = { onPick(choices[rowStart]) },
                            modifier = Modifier.weight(1f)
                        )
                        if (rowStart + 1 < choices.size) {
                            ThemeCard(
                                choice = choices[rowStart + 1],
                                selected = current == choices[rowStart + 1],
                                onClick = { onPick(choices[rowStart + 1]) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    /**
     * New theme page (v1.0.274, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — one intro
     * line, the appearance-mode group, the interface-style
     * group and the four theme cards — redrawn under
     * MaterialExpressiveTheme with the expressive motion
     * scheme, emphasised group titles, extra-large theme
     * cards and a staggered entrance. The colour scheme is
     * the app's own current four-theme palette, passed
     * straight through. This page has no Button /
     * TextButton at all (the rows are selectable ListItems
     * and the theme cards are Card onClick), so there is no
     * shapes() call to make.
     */
    @Composable
    fun ExpressiveThemesLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("主題", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    ExpressiveThemesEnter(0) {
                        Text(
                            tr("點一下就換，整個 App 立刻跟著變。", lang),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveThemesEnter(1) {
                        Column {
                            // Appearance mode (v1.0.67): follow the system, or
                            // pin light / dark. Same radio-row shape as the
                            // settings pages; a tap applies at once.
                            Text(
                                tr("外觀模式", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    com.tuxunqr.android.data.AppearanceLogic.SYSTEM to
                                        (tr("跟隨系統", lang) to tr("跟著手機的深色模式走", lang)),
                                    com.tuxunqr.android.data.AppearanceLogic.LIGHT to
                                        (tr("淺色", lang) to tr("一直用淺色", lang)),
                                    com.tuxunqr.android.data.AppearanceLogic.DARK to
                                        (tr("深色", lang) to tr("一直用深色", lang))
                                ).forEach { (value, texts) ->
                                    val rowShape = when (value) {
                                        com.tuxunqr.android.data.AppearanceLogic.SYSTEM -> settingsGroupTopShape()
                                        com.tuxunqr.android.data.AppearanceLogic.DARK -> settingsGroupBottomShape()
                                        else -> MaterialTheme.shapes.small
                                    }
                                    SettingsRowCard(rowShape) {
                                        ListItem(
                                            headlineContent = { Text(texts.first) },
                                            supportingContent = { Text(texts.second) },
                                            leadingContent = {
                                                // Accessibility (v1.0.243): the button's own
                                                // onClick kept it a separate unnamed node
                                                // ("radio button, selected"); the row now
                                                // carries selectable(Role.RadioButton) and
                                                // the button is click-less, so one stop
                                                // reads "label, radio button, selected".
                                                RadioButton(
                                                    selected = appearanceMode == value,
                                                    onClick = null
                                                )
                                            },
                                            modifier = Modifier.selectable(
                                                selected = appearanceMode == value,
                                                role = Role.RadioButton
                                            ) {
                                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                                onAppearanceMode(value)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveThemesEnter(2) {
                        Column {
                            // Interface style (v1.0.266): classic home page or
                            // the new Material 3 Expressive home page. Same
                            // radio-row shape as the appearance mode above; a tap
                            // applies at once, no restart.
                            Text(
                                tr("界面風格", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    com.tuxunqr.android.data.UiStyle.EXPRESSIVE to
                                        (tr("最新 M3E", lang) to tr("新版 expressive 首頁，大圓角、強調字階與活潑動效", lang)),
                                    com.tuxunqr.android.data.UiStyle.CLASSIC to
                                        (tr("經典 UI", lang) to tr("原來的首頁與配色，行為不變", lang))
                                ).forEach { (value, texts) ->
                                    val rowShape = if (value == com.tuxunqr.android.data.UiStyle.EXPRESSIVE) settingsGroupTopShape() else settingsGroupBottomShape()
                                    SettingsRowCard(rowShape) {
                                        ListItem(
                                            headlineContent = { Text(texts.first) },
                                            supportingContent = { Text(texts.second) },
                                            leadingContent = {
                                                RadioButton(
                                                    selected = uiStyle == value,
                                                    onClick = null
                                                )
                                            },
                                            modifier = Modifier.selectable(
                                                selected = uiStyle == value,
                                                role = Role.RadioButton
                                            ) {
                                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                                onUiStyle(value)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveThemesEnter(3) {
                        Column {
                            Text(
                                tr("主題色", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val choices = ThemeChoice.entries
                                for (rowStart in choices.indices step 2) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ThemeCard(
                                            choice = choices[rowStart],
                                            selected = current == choices[rowStart],
                                            onClick = { onPick(choices[rowStart]) },
                                            modifier = Modifier.weight(1f),
                                            expressive = true
                                        )
                                        if (rowStart + 1 < choices.size) {
                                            ThemeCard(
                                                choice = choices[rowStart + 1],
                                                selected = current == choices[rowStart + 1],
                                                onClick = { onPick(choices[rowStart + 1]) },
                                                modifier = Modifier.weight(1f),
                                                expressive = true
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
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveThemesLayout()
    } else {
        ClassicThemesLayout()
    }
}


/**
 * Staggered entrance for one theme-page block (v1.0.274, reworked
 * v1.0.275 for the theme-page collapse): same look as before —
 * fade in plus a short rise, 300ms, 60ms more delay per block,
 * runs once when the theme page opens — but collapse-proof. The
 * v1.0.274 version drove the entrance through AnimatedVisibility
 * + MutableTransitionState, and on the user's phone the four
 * blocks stayed folded to zero height after any state change
 * (only the last row of each block kept its height; the classic
 * layout, which has no AnimatedVisibility, never folded). This
 * version lays the content out at full size always and only
 * animates drawing: an Animatable progress drives alpha and a
 * graphicsLayer rise, so even if the animation re-runs the layout
 * can only fade in again, never collapse.
 */
@Composable
private fun ExpressiveThemesEnter(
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

/**
 * About page: version plus the full changelog — the current
 * version's card on top, every older version below as its own
 * collapsible card (collapsed to a one-line version header).
 */
@Composable
fun AboutScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    onBack: () -> Unit,
    onFaq: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current

    /**
     * Classic about page (v1.0.272 and earlier): the Scaffold
     * block moved out of the AboutScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicAboutLayout() {
        Scaffold(topBar = { BackTopBar(tr("關於", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                AppIconImage(80.dp)
                Spacer(Modifier.height(12.dp))
                Text("TuxunQR", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。", lang),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                MoreEntry(
                    Icons.Filled.HelpOutline,
                    tr("常見問題", lang),
                    tr("用之前先看看，常見的小問題都在這裡", lang),
                    onFaq
                )
                Spacer(Modifier.height(24.dp))
                ChangelogVersionCard(
                    entry = com.tuxunqr.android.data.Changelog.current(),
                    heading = tr("更新記錄 · v%s", lang).format(BuildConfig.VERSION_NAME)
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    tr("以前的版本", lang),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                com.tuxunqr.android.data.Changelog.previous().forEach { older ->
                    ChangelogVersionCard(entry = older, heading = "v${older.version}")
                    Spacer(Modifier.height(12.dp))
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))
                Text(
                    tr("開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n", lang) +
                        tr("源代碼：github.com/liyuzhou79-star/TuxunQR", lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    /**
     * New about page (v1.0.273, Material 3 Expressive 1.5.0;
     * layout beautified v1.0.324): the header now sits in a
     * big rounded hero card (icon + app name + version), the
     * FAQ entry follows, then a new "About" group of three
     * rows (view source / open source licences / get updates,
     * each opening the browser), then the current version's
     * card on top, the older versions below, and the licence
     * note — redrawn under MaterialExpressiveTheme with the
     * expressive motion scheme, emphasised titles, extra-large
     * card shapes and a staggered entrance. The colour scheme
     * is the app's own current four-theme palette, passed
     * straight through. This page has no Button / TextButton
     * at all (the rows are Cards onClick, the card headers
     * are clickable rows), so there is no shapes() call to
     * make. The "Debug" log group from the user's 2026-12-05
     * About-page spec is NOT built here: the app has no log
     * system at all (no log page, no save-log switch, no
     * export-log), so that group needs a log system first —
     * recorded as observation ㉙, awaiting his word.
     */
    @Composable
    fun ExpressiveAboutLayout() {
        val context = androidx.compose.ui.platform.LocalContext.current
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("關於", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveAboutEnter(0) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                            ) {
                                AppIconImage(80.dp)
                                Spacer(Modifier.height(12.dp))
                                Text("TuxunQR", style = MaterialTheme.typography.headlineMediumEmphasized)
                                Text(
                                    "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    tr("免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。", lang),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    ExpressiveAboutEnter(1) {
                        MoreEntry(
                            Icons.Filled.HelpOutline,
                            tr("常見問題", lang),
                            tr("用之前先看看，常見的小問題都在這裡", lang),
                            onFaq,
                            expressive = true
                        )
                    }
                    ExpressiveAboutEnter(2) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            MoreEntry(
                                Icons.Filled.Code,
                                tr("查看原始碼", lang),
                                "github.com/liyuzhou79-star/TuxunQR",
                                onClick = {
                                    com.tuxunqr.android.util.Actions.openUrl(
                                        context,
                                        "https://github.com/liyuzhou79-star/TuxunQR"
                                    )
                                },
                                expressive = true,
                                shape = settingsGroupTopShape()
                            )
                            MoreEntry(
                                Icons.Filled.Description,
                                tr("開放原始碼許可", lang),
                                "GPLv3",
                                onClick = {
                                    com.tuxunqr.android.util.Actions.openUrl(
                                        context,
                                        "https://github.com/liyuzhou79-star/TuxunQR/blob/main/LICENSE"
                                    )
                                },
                                expressive = true,
                                shape = MaterialTheme.shapes.small
                            )
                            MoreEntry(
                                Icons.Filled.SystemUpdate,
                                tr("取得更新", lang),
                                "GitHub Releases",
                                onClick = {
                                    com.tuxunqr.android.util.Actions.openUrl(
                                        context,
                                        "https://github.com/liyuzhou79-star/TuxunQR/releases"
                                    )
                                },
                                expressive = true,
                                shape = settingsGroupBottomShape()
                            )
                        }
                    }
                    ExpressiveAboutEnter(3) {
                        ChangelogVersionCard(
                            entry = com.tuxunqr.android.data.Changelog.current(),
                            heading = tr("更新記錄 · v%s", lang).format(BuildConfig.VERSION_NAME),
                            expressive = true
                        )
                    }
                    ExpressiveAboutEnter(4) {
                        Text(
                            tr("以前的版本", lang),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ExpressiveAboutEnter(5) {
                        Column {
                            com.tuxunqr.android.data.Changelog.previous().forEach { older ->
                                ChangelogVersionCard(
                                    entry = older,
                                    heading = "v${older.version}",
                                    expressive = true
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                    ExpressiveAboutEnter(6) {
                        Column(
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                        ) {
                            HorizontalDivider()
                            Spacer(Modifier.height(16.dp))
                            Text(
                                tr("開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n", lang) +
                                    tr("源代碼：github.com/liyuzhou79-star/TuxunQR", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveAboutLayout()
    } else {
        ClassicAboutLayout()
    }
}

/**
 * Staggered entrance for one about-page block (v1.0.273, reworked
 * v1.0.279 for the collapse): same look as before — fade in plus
 * a short rise, 300ms, 60ms more delay per block, runs once when
 * the about page opens — but collapse-proof. The v1.0.273 version
 * drove the entrance through AnimatedVisibility +
 * MutableTransitionState, which folds to zero height after a state
 * change (.274 theme-page lesson, .275 fix). This version lays the
 * content out at full size always and only animates drawing: an
 * Animatable progress drives alpha and a graphicsLayer rise, so
 * even if the animation re-runs the layout can only fade in again,
 * never collapse.
 */
@Composable
private fun ExpressiveAboutEnter(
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

/**
 * One collapsible changelog card: a one-line header (version or
 * "更新記錄 · vX") with a rotating chevron; tapping expands the
 * version's sections with the same animation as always. Each
 * card's expanded state is its own, so several versions can be
 * open at once.
 */
@Composable
private fun ChangelogVersionCard(
    entry: com.tuxunqr.android.data.ChangelogEntry,
    heading: String,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by remember(entry.version) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300),
        label = "changelogChevron-${entry.version}"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Accessibility (v1.0.183): same fix as the
                    // FAQ card header — at least 48dp tall, and
                    // one merged stop announcing the heading
                    // with its expanded state instead of an
                    // unnamed clickable plus a detached chevron
                    // image. The chevron is decorative now.
                    .heightIn(min = 48.dp)
                    .clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        expanded = !expanded
                    }
                    .semantics(mergeDescendants = true) {
                        contentDescription =
                            heading +
                                if (expanded) tr("，已展開", lang) else tr("，已收起", lang)
                    },
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    heading,
                    style = if (expressive) MaterialTheme.typography.titleLargeEmphasized
                    else MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(),
                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
            ) {
                Column {
                    com.tuxunqr.android.data.Changelog.displaySections(entry, lang)
                        .forEach { section ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            section.title,
                            style = if (expressive) MaterialTheme.typography.titleMediumEmphasized
                            else MaterialTheme.typography.titleMedium
                        )
                        section.lines.forEach { line ->
                            Text(
                                "· $line",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
