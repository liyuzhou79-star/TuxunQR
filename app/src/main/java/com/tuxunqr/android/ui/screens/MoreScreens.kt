package com.tuxunqr.android.ui.screens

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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.ThemeCard

/** 更多功能: four entries into history / themes / settings / about. */
@Composable
fun MoreScreen(
    onBack: () -> Unit,
    onHistory: () -> Unit,
    onThemes: () -> Unit,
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
            MoreEntry(Icons.Filled.History, "歷史記錄", "掃過和做過的都在這裡，可搜可刪", onHistory)
            MoreEntry(Icons.Filled.Palette, "主題", "黑白、紫、粉、藍四種主題色", onThemes)
            MoreEntry(Icons.Filled.Settings, "設置", "震動、提示音、權限", onSettings)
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

/** About page: version plus the changelog for the current version only. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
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
                "v1.0.0",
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
                    Text("更新記錄 · v1.0.0", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Text("新功能", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "· 相機掃描 QR 碼與常見條碼，也能從相冊導入圖片識別\n" +
                            "· 掃到網址一鍵打開、WiFi 一鍵連接、名片一鍵存聯繫人\n" +
                            "· 製作文字、網址、WiFi、名片四種 QR 碼，可保存到相冊、分享給朋友\n" +
                            "· 歷史記錄自動保存，可搜索、可刪除、點開就能再用",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("體驗", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "· 四種主題色（黑白、紫、粉、藍），第一次打開就能選，之後隨時換\n" +
                            "· 掃描成功有震動和提示音，都能在設置裡關掉\n" +
                            "· 全部識別在本機完成，不聯網、不收集任何數據",
                        style = MaterialTheme.typography.bodyMedium
                    )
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
