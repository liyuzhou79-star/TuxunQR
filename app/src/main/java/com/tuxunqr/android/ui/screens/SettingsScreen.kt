package com.tuxunqr.android.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.ui.components.BackTopBar
import kotlinx.coroutines.launch

/**
 * Settings is a group hub (level 1). Each group opens its own page
 * (level 2); the scan-habits switches live one level deeper (level 3).
 * Groups follow what the settings actually belong to — nothing is
 * flat-listed on one long screen any more.
 */
@Composable
fun SettingsScreen(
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
    Scaffold(topBar = { BackTopBar("設置", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
        ) {
            GroupEntry(Icons.Filled.QrCodeScanner, "掃描", "震動、提示音、反色識別、掃描習慣", onScanGroup)
            GroupEntry(Icons.Filled.QrCode2, "製作", "生成 QR 碼時的預設", onCreateGroup)
            GroupEntry(Icons.Filled.Tune, "通用", "打開 App 時先到哪一頁", onGeneralGroup)
            GroupEntry(Icons.Filled.Palette, "外觀", "主題，當前：$themeLabel", onThemes)
            GroupEntry(Icons.Filled.History, "數據", "歷史記錄、備份、導出、清空", onDataGroup)
            GroupEntry(Icons.Filled.Lock, "權限", "逐項看授權狀態", onPermissions)
            GroupEntry(Icons.Filled.Info, "關於", "版本與更新記錄", onAbout)
        }
    }
}

@Composable
private fun GroupEntry(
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

/** Level 2: everything about scanning behaviour. */
@Composable
fun SettingsScanScreen(
    settings: SettingsStore,
    onBack: () -> Unit,
    onHabits: () -> Unit
) {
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
    Scaffold(topBar = { BackTopBar("掃描", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            SwitchRow(
                title = "掃描成功震動",
                subtitle = "掃到碼時震一下，確認掃到了",
                checked = vibrate,
                onCheckedChange = {
                    vibrate = it
                    settings.vibrateOnScan = it
                }
            )
            SwitchRow(
                title = "掃描成功提示音",
                subtitle = "掃到碼時響一聲提示音",
                checked = sound,
                onCheckedChange = {
                    sound = it
                    settings.soundOnScan = it
                }
            )
            SwitchRow(
                title = "反色碼識別",
                subtitle = "黑底白字的反色碼也嘗試識別",
                checked = invert,
                onCheckedChange = {
                    invert = it
                    settings.invertScan = it
                }
            )
            SwitchRow(
                title = "暗光自動開手電筒",
                subtitle = "太暗時自動開手電筒，變亮後自動關；手動開關的優先",
                checked = autoTorch,
                onCheckedChange = {
                    autoTorch = it
                    settings.autoTorchOnLowLight = it
                }
            )
            SwitchRow(
                title = "掃描時保持屏幕常亮",
                subtitle = "在掃描頁時屏幕不會自動熄滅，離開掃描頁就恢復",
                checked = keepScreenOn,
                onCheckedChange = {
                    keepScreenOn = it
                    settings.keepScreenOnScan = it
                }
            )
            SwitchRow(
                title = "節能掃描",
                subtitle = "長時間沒掃到碼時自動降低掃描頻率省電，掃到立刻恢復全速",
                checked = powerSave,
                onCheckedChange = {
                    powerSave = it
                    settings.powerSaveScan = it
                }
            )
            Text(
                "取景框大小",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            com.tuxunqr.android.qr.ViewfinderLogic.STEPS.forEach { step ->
                ListItem(
                    headlineContent = {
                        Text("取景框 · " + com.tuxunqr.android.qr.ViewfinderLogic.label(step))
                    },
                    supportingContent = {
                        Text(
                            when (step) {
                                com.tuxunqr.android.qr.ViewfinderLogic.SMALL ->
                                    "框更小，近距離掃小碼更順手"
                                com.tuxunqr.android.qr.ViewfinderLogic.LARGE ->
                                    "框更大，大碼和遠一點的碼更好對準"
                                else -> "不大不小，平時用這個就好"
                            }
                        )
                    },
                    leadingContent = {
                        RadioButton(
                            selected = viewfinder == step,
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                viewfinder = step
                                settings.viewfinderSize = step
                            }
                        )
                    },
                    modifier = Modifier.clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        viewfinder = step
                        settings.viewfinderSize = step
                    }
                )
            }
            ListItem(
                headlineContent = { Text("掃描習慣") },
                supportingContent = { Text("自動複製、自動打開網址、支付碼自動打開、連續掃描保存與去重") },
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

/** Level 3: the scan-habit switches. */
@Composable
fun SettingsScanHabitsScreen(
    settings: SettingsStore,
    onBack: () -> Unit
) {
    var autoCopy by remember { mutableStateOf(settings.autoCopyOnScan) }
    var autoOpen by remember { mutableStateOf(settings.autoOpenUrlOnScan) }
    var autoOpenPayment by remember { mutableStateOf(settings.autoOpenPaymentCode) }
    var contSave by remember { mutableStateOf(settings.continuousAutoSave) }
    var dedupeOnce by remember { mutableStateOf(settings.continuousDedupeOnce) }
    Scaffold(topBar = { BackTopBar("掃描習慣", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            SwitchRow(
                title = "掃到自動複製",
                subtitle = "掃到內容後自動放進剪貼板",
                checked = autoCopy,
                onCheckedChange = {
                    autoCopy = it
                    settings.autoCopyOnScan = it
                }
            )
            SwitchRow(
                title = "掃到網址自動打開",
                subtitle = "掃到網址直接用瀏覽器打開，不進結果頁",
                checked = autoOpen,
                onCheckedChange = {
                    autoOpen = it
                    settings.autoOpenUrlOnScan = it
                }
            )
            SwitchRow(
                title = "掃到支付碼自動打開",
                subtitle = "識別到微信、支付寶或雲閃付收款碼後，自動打開對應的 App 去付款；默認關，免得被假碼誘導自動跳到付款頁",
                checked = autoOpenPayment,
                onCheckedChange = {
                    autoOpenPayment = it
                    settings.autoOpenPaymentCode = it
                }
            )
            SwitchRow(
                title = "連續模式自動保存",
                subtitle = "連續掃描時，每掃到一個就存進歷史",
                checked = contSave,
                onCheckedChange = {
                    contSave = it
                    settings.continuousAutoSave = it
                }
            )
            SwitchRow(
                title = "同一條碼只記一次",
                subtitle = "連續掃描時，同一個碼在這一批裡只記第一條",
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

/** Level 2: create defaults. */
@Composable
fun SettingsCreateScreen(
    settings: SettingsStore,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var ecLevel by remember { mutableStateOf(settings.defaultEcLevel) }
    Scaffold(topBar = { BackTopBar("製作", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Text(
                "預設糾錯等級",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Text(
                "製作 QR 碼時默認用這個等級，製作頁裡也能臨時改。等級越高越耐遮擋，碼也越密。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            listOf("L", "M", "Q", "H").forEach { level ->
                ListItem(
                    headlineContent = { Text("等級 $level") },
                    supportingContent = {
                        Text(
                            when (level) {
                                "L" -> "約能修復 7% 損壞，碼最疏"
                                "M" -> "約能修復 15% 損壞，常用默認"
                                "Q" -> "約能修復 25% 損壞"
                                else -> "約能修復 30% 損壞，碼最密"
                            }
                        )
                    },
                    leadingContent = {
                        RadioButton(
                            selected = ecLevel == level,
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                ecLevel = level
                                settings.defaultEcLevel = level
                            }
                        )
                    },
                    modifier = Modifier.clickable {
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

/** Level 2: general behaviour — where opening the app lands. */
@Composable
fun SettingsGeneralScreen(
    settings: SettingsStore,
    language: String,
    onLanguageChange: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = com.tuxunqr.android.ui.LocalAppLanguage.current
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
    Scaffold(topBar = { BackTopBar("通用", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Text(
                "打開 App 時",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Text(
                "下次打開 TuxunQR 先到哪一頁。第一次使用時的主題和權限步驟還是會先走完。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(8.dp))
            listOf(
                com.tuxunqr.android.data.StartDestinationLogic.HOME to
                    ("主頁" to "先到主頁"),
                com.tuxunqr.android.data.StartDestinationLogic.SCAN to
                    ("直接掃描" to "打開就進掃描頁")
            ).forEach { (value, texts) ->
                ListItem(
                    headlineContent = { Text(texts.first) },
                    supportingContent = { Text(texts.second) },
                    leadingContent = {
                        RadioButton(
                            selected = startDestination == value,
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                startDestination = value
                                settings.startDestination = value
                            }
                        )
                    },
                    modifier = Modifier.clickable {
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
                        "簡體中文"
                    com.tuxunqr.android.data.LanguageLogic.TRADITIONAL ->
                        "繁體中文"
                    com.tuxunqr.android.data.LanguageLogic.ENGLISH ->
                        "English"
                    else -> "跟隨系統"
                }
                ListItem(
                    headlineContent = {
                        Text(
                            com.tuxunqr.android.data.tr(label, lang)
                        )
                    },
                    leadingContent = {
                        RadioButton(
                            selected = languageChoice == value,
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                languageChoice = value
                                onLanguageChange(value)
                            }
                        )
                    },
                    modifier = Modifier.clickable {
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

/** Level 2: history data — open it, export from it, or clear it. */
@Composable
fun SettingsDataScreen(
    historyCount: Int,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onClearHistory: () -> Unit,
    storageUsage: () -> com.tuxunqr.android.data.StorageLogic.Usage? = { null },
    onClearShareCache: () -> Long = { 0L },
    usageSummary: com.tuxunqr.android.data.UsageSummaryLogic.Summary? = null
) {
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
    Scaffold(
        topBar = { BackTopBar("數據", onBack) },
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
                "使用小結",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            // Derived on-device from the history itself (see
            // UsageSummaryLogic); an empty history gets one
            // guidance row instead of a card full of zeroes.
            val summary = usageSummary
            if (summary != null) {
                ListItem(
                    headlineContent = { Text("累計掃描") },
                    supportingContent = { Text("${summary.scans} 條") },
                    leadingContent = {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    }
                )
                ListItem(
                    headlineContent = { Text("累計製作") },
                    supportingContent = { Text("${summary.creates} 條") },
                    leadingContent = {
                        Icon(Icons.Filled.QrCode2, contentDescription = null)
                    }
                )
                ListItem(
                    headlineContent = { Text("收藏") },
                    supportingContent = { Text("${summary.favorites} 條") },
                    leadingContent = {
                        Icon(Icons.Filled.Star, contentDescription = null)
                    }
                )
                ListItem(
                    headlineContent = { Text("使用天數") },
                    supportingContent = { Text("第 ${summary.daysUsed} 天") },
                    leadingContent = {
                        Icon(Icons.Filled.DateRange, contentDescription = null)
                    }
                )
                if (summary.topScanFormat != null) {
                    ListItem(
                        headlineContent = { Text("最常掃的格式") },
                        supportingContent = {
                            Text(
                                com.tuxunqr.android.qr.FormatNames
                                    .displayName(summary.topScanFormat) +
                                    " · ${summary.topScanFormatCount} 條"
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Filled.QrCode, contentDescription = null)
                        }
                    )
                }
            } else {
                ListItem(
                    headlineContent = { Text("還沒有記錄") },
                    supportingContent = {
                        Text("掃過或做過之後，這裡會統計你的使用情況")
                    },
                    leadingContent = {
                        Icon(Icons.Filled.History, contentDescription = null)
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "本機數據",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            val currentUsage = usage
            if (currentUsage != null) {
                ListItem(
                    headlineContent = { Text("歷史記錄") },
                    supportingContent = {
                        Text(
                            "${currentUsage.historyCount} 條 · " +
                                com.tuxunqr.android.data.StorageLogic
                                    .formatBytes(currentUsage.historyBytes)
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.History, contentDescription = null) }
                )
                ListItem(
                    headlineContent = { Text("製作模板") },
                    supportingContent = { Text("${currentUsage.templateCount} 個") },
                    leadingContent = { Icon(Icons.Filled.QrCode2, contentDescription = null) }
                )
                ListItem(
                    headlineContent = { Text("製作草稿") },
                    supportingContent = {
                        Text(
                            com.tuxunqr.android.data.StorageLogic
                                .formatBytes(currentUsage.draftBytes)
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.EditNote, contentDescription = null) }
                )
                ListItem(
                    headlineContent = { Text("分享緩存") },
                    supportingContent = {
                        Text(
                            com.tuxunqr.android.data.StorageLogic
                                .formatBytes(currentUsage.shareCacheBytes) +
                                "（分享圖片時留下的副本）"
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.Share, contentDescription = null) }
                )
                ListItem(
                    headlineContent = { Text("合計") },
                    supportingContent = {
                        Text(
                            com.tuxunqr.android.data.StorageLogic
                                .formatBytes(currentUsage.totalBytes)
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.Storage, contentDescription = null) }
                )
                ListItem(
                    headlineContent = { Text("清理分享緩存") },
                    supportingContent = { Text("只清分享留下的圖片副本，歷史、設置、模板都不動") },
                    leadingContent = {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null)
                    },
                    modifier = Modifier.clickable(
                        enabled = currentUsage.shareCacheBytes > 0
                    ) {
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
                                "已清理分享緩存，騰出了 " +
                                    com.tuxunqr.android.data.StorageLogic
                                        .formatBytes(freed)
                            )
                        }
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            ListItem(
                headlineContent = { Text("歷史記錄") },
                supportingContent = { Text("現在有 $historyCount 條，備份、恢復、導出都在歷史頁裡") },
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
                headlineContent = { Text("清空歷史") },
                supportingContent = { Text("把掃描和製作的記錄全刪掉，刪了找不回來") },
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
            title = { Text("清空全部記錄？") },
            text = { Text("掃描和製作的歷史都會刪掉，刪了就找不回來了。") },
            confirmButton = {
                Button(onClick = {
                    confirmClear = false
                    onClearHistory()
                    refreshTick++
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // The one switch row behind every settings toggle: the flip
    // gets its tap feedback here, whichever control was touched
    // (v1.0.103 audit).
    val flip = { now: Boolean ->
        com.tuxunqr.android.util.Feedback.lightTap(context)
        onCheckedChange(now)
    }
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = flip)
        },
        modifier = Modifier.clickable { flip(!checked) }
    )
}
