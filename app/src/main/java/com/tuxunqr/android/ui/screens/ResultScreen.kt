package com.tuxunqr.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.util.Actions
import kotlinx.coroutines.launch

/** Shows a decoded payload and the actions that make sense for its type. */
@Composable
fun ResultScreen(content: ScanContent, onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val typeLabel = when (content) {
        is ScanContent.Url -> "網址"
        is ScanContent.Wifi -> "WiFi"
        is ScanContent.Contact -> "名片"
        is ScanContent.PlainText -> "文字"
    }
    val formatLabel = when (content) {
        is ScanContent.PlainText -> content.format
        else -> "QR_CODE"
    }

    Scaffold(
        topBar = { BackTopBar("掃描結果", onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            AssistChip(
                onClick = { },
                label = { Text("$typeLabel · ${formatLabel ?: "QR_CODE"}") }
            )
            Spacer(Modifier.height(16.dp))

            when (content) {
                is ScanContent.Wifi -> {
                    InfoCard(
                        lines = listOf(
                            "名稱" to content.ssid,
                            "密碼" to (content.password ?: "（無密碼）"),
                            "加密" to content.security
                        )
                    )
                }
                is ScanContent.Contact -> {
                    InfoCard(
                        lines = buildList {
                            add("姓名" to content.name)
                            content.phones.forEach { add("電話" to it) }
                            content.emails.forEach { add("郵箱" to it) }
                            content.org?.takeIf { it.isNotBlank() }?.let { add("公司" to it) }
                        }
                    )
                }
                else -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Text(
                            content.raw,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Primary action per type
            when (content) {
                is ScanContent.Url -> BigAction("打開網址") {
                    if (!Actions.openUrl(context, content.url)) {
                        scope.launch { snackbar.showSnackbar("沒有能打開這個網址的 App") }
                    }
                }
                is ScanContent.Wifi -> BigAction("連接這個 WiFi") {
                    Actions.connectWifi(context, content) { ok ->
                        scope.launch {
                            if (ok) {
                                snackbar.showSnackbar("已連接 ${content.ssid}")
                            } else {
                                snackbar.showSnackbar("系統沒能連上，可以複製密碼後到系統設置裡手動連接")
                            }
                        }
                    }
                }
                is ScanContent.Contact -> BigAction("存到聯繫人") {
                    if (!Actions.saveContact(context, content)) {
                        scope.launch { snackbar.showSnackbar("沒有找到聯繫人 App") }
                    }
                }
                is ScanContent.PlainText -> BigAction("複製") {
                    Actions.copyText(context, content.raw)
                    scope.launch { snackbar.showSnackbar("已複製") }
                }
            }

            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (content is ScanContent.Wifi) {
                    SecondaryAction("複製密碼") {
                        Actions.copyText(context, content.password ?: "")
                        scope.launch { snackbar.showSnackbar("密碼已複製") }
                    }
                    SecondaryAction("打開系統 WiFi 設置") {
                        Actions.openWifiSettings(context)
                    }
                }
                if (content !is ScanContent.PlainText) {
                    SecondaryAction("複製全部") {
                        Actions.copyText(context, content.raw)
                        scope.launch { snackbar.showSnackbar("已複製") }
                    }
                }
                SecondaryAction("分享") {
                    Actions.shareText(context, content.raw)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InfoCard(lines: List<Pair<String, String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            lines.forEach { (label, value) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    value.ifBlank { "（空）" },
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun BigAction(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SecondaryAction(label: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Text(label)
    }
}
