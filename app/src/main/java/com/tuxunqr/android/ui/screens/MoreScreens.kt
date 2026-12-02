package com.tuxunqr.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.BuildConfig
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.ThemeCard

/** 更多功能: level-1 entries into history / settings / about. */
@Composable
fun MoreScreen(
    onBack: () -> Unit,
    onGuide: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    favoritesCount: Int = 0,
    onFavorites: () -> Unit = {}
) {
    Scaffold(topBar = { BackTopBar("更多功能", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MoreEntry(Icons.Filled.Apps, "功能導覽", "主要功能都在這裡，能直達的點一下就過去", onGuide)
            MoreEntry(Icons.Filled.History, "歷史記錄", "掃過和做過的都在這裡，可搜、可刪、可導出", onHistory)
            MoreEntry(
                Icons.Filled.Star,
                "我的收藏",
                if (favoritesCount > 0) {
                    "收藏的 $favoritesCount 條都在這裡"
                } else {
                    "還沒有收藏，點歷史記錄裡的星標就能收進來"
                },
                onFavorites
            )
            MoreEntry(Icons.Filled.Settings, "設置", "掃描、製作、外觀、數據、權限，都分好組了", onSettings)
            MoreEntry(Icons.Filled.Info, "關於", "版本與更新記錄", onAbout)
        }
    }
}

@Composable
private fun MoreEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        ListItem(
            headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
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
    onAppearanceMode: (String) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Scaffold(topBar = { BackTopBar("主題", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                "點一下就換，整個 App 立刻跟著變。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            // Appearance mode (v1.0.67): follow the system, or
            // pin light / dark. Same radio-row shape as the
            // settings pages; a tap applies at once.
            Text(
                "外觀模式",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            listOf(
                com.tuxunqr.android.data.AppearanceLogic.SYSTEM to
                    ("跟隨系統" to "跟著手機的深色模式走"),
                com.tuxunqr.android.data.AppearanceLogic.LIGHT to
                    ("淺色" to "一直用淺色"),
                com.tuxunqr.android.data.AppearanceLogic.DARK to
                    ("深色" to "一直用深色")
            ).forEach { (value, texts) ->
                ListItem(
                    headlineContent = { Text(texts.first) },
                    supportingContent = { Text(texts.second) },
                    leadingContent = {
                        RadioButton(
                            selected = appearanceMode == value,
                            onClick = {
                                com.tuxunqr.android.util.Feedback
                                    .lightTap(context)
                                onAppearanceMode(value)
                            }
                        )
                    },
                    modifier = Modifier.clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onAppearanceMode(value)
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "主題色",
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
 * About page: version plus the full changelog — the current
 * version's card on top, every older version below as its own
 * collapsible card (collapsed to a one-line version header).
 */
@Composable
fun AboutScreen(onBack: () -> Unit, onFaq: () -> Unit = {}) {
    Scaffold(topBar = { BackTopBar("關於", onBack) }) { padding ->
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
                "免費開源的 QR 碼與條碼掃描器，本地識別、無廣告、無追蹤。",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            MoreEntry(
                Icons.Filled.HelpOutline,
                "常見問題",
                "用之前先看看，常見的小問題都在這裡",
                onFaq
            )
            Spacer(Modifier.height(24.dp))
            ChangelogVersionCard(
                entry = com.tuxunqr.android.data.Changelog.current(),
                heading = "更新記錄 · v${BuildConfig.VERSION_NAME}"
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "以前的版本",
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
                "開源許可：本 App 以 GPLv3 發布；掃碼與生成使用 ZXing（Apache 2.0），相機使用 CameraX。\n" +
                    "源代碼：github.com/liyuzhou79-star/TuxunQR",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
        }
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
    heading: String
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by remember(entry.version) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300),
        label = "changelogChevron-${entry.version}"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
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
                                if (expanded) "，已展開" else "，已收起"
                    },
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    heading,
                    style = MaterialTheme.typography.titleLarge,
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
                    entry.sections.forEach { section ->
                        Spacer(Modifier.height(12.dp))
                        Text(
                            section.title,
                            style = MaterialTheme.typography.titleMedium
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
