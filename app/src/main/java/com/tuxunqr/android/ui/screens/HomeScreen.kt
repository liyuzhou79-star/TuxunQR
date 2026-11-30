package com.tuxunqr.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.ui.components.AppIconImage

/**
 * Home page in the layout fixed by the product owner: icon + name +
 * version on top, a short three-to-four line description, then three
 * big entry cards in order: 識別QR / 製作QR / 更多功能.
 */
@Composable
fun HomeScreen(
    onScan: () -> Unit,
    onCreate: () -> Unit,
    onMore: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        AppIconImage(96.dp)
        Spacer(Modifier.height(14.dp))
        Text("TuxunQR", style = MaterialTheme.typography.displaySmall)
        Text(
            "v1.0.0",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "免費開源的 QR 碼與條碼掃描器。\n" +
                "全部識別都在本機完成，不聯網、無廣告、無追蹤。\n" +
                "掃到網址一鍵打開、WiFi 一鍵連接、名片一鍵存聯繫人。\n" +
                "也能自己製作 QR 碼，保存到相冊或分享給朋友。",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        HomeEntryCard(
            icon = Icons.Filled.QrCodeScanner,
            title = "識別QR",
            subtitle = "相機掃描、相冊導入",
            onClick = onScan
        )
        Spacer(Modifier.height(16.dp))
        HomeEntryCard(
            icon = Icons.Filled.QrCode2,
            title = "製作QR",
            subtitle = "文字、網址、WiFi、名片",
            onClick = onCreate
        )
        Spacer(Modifier.height(16.dp))
        HomeEntryCard(
            icon = Icons.Filled.Apps,
            title = "更多功能",
            subtitle = "歷史記錄、主題、設置、關於",
            onClick = onMore
        )
        Spacer(Modifier.height(28.dp))
        Text(
            "開源軟件 · 本地識別 · 不收集任何數據",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HomeEntryCard(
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
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
