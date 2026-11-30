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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit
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
            MoreEntry(Icons.Filled.History, "歷史記錄", "掃過和做過的都在這裡，可搜、可刪、可導出", onHistory)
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
    Card(
        onClick = onClick,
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
    onBack: () -> Unit
) {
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

/** About page: version plus a collapsible changelog (current version only). */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    var changelogExpanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (changelogExpanded) 180f else 0f,
        animationSpec = tween(300),
        label = "changelogChevron"
    )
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
                            .clickable { changelogExpanded = !changelogExpanded },
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(
                            "更新記錄 · v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Filled.ExpandMore,
                            contentDescription = if (changelogExpanded) "收起" else "展開",
                            modifier = Modifier.rotate(chevronRotation)
                        )
                    }
                    AnimatedVisibility(
                        visible = changelogExpanded,
                        enter = expandVertically(animationSpec = tween(300)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
                    ) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            Text("修復", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "· 打開相機閃退的問題修好了\n" +
                                    "· 生成的圖片改存到下載目錄，圖庫和文件管理器都能找到，保存結果會告訴你文件名",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("新功能", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "· 連續掃描：一口氣掃一批，自動去重、自動進歷史\n" +
                                    "· 製作多了條碼（Code128、EAN-13、UPC-A、Code39）和電話、郵箱、短信、位置四種 QR\n" +
                                    "· 掃描結果多了電話、郵箱、短信、位置、日曆事件，都能一鍵撥號、寫信、打開地圖、加日曆\n" +
                                    "· 黑底白字的反色碼也能認了（設置裡可關）\n" +
                                    "· 歷史可以收藏、按今天和更早分組，還能導出成 CSV 或 TXT\n" +
                                    "· 製作 QR 能選顏色、糾錯等級，還能把 App 圖標放中間\n" +
                                    "· 掃描頁能放大縮小、切換前後攝像頭、點哪裡對焦哪裡\n" +
                                    "· 長按桌面圖標可以直接進掃描或製作",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("體驗", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "· 權限在第一次打開時一次說清、一次授好，之後不再反覆問\n" +
                                    "· 設置改成分組菜單，找東西更快\n" +
                                    "· 主頁介紹變短了，一眼看完",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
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
