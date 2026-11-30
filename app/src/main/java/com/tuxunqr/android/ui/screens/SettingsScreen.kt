package com.tuxunqr.android.ui.screens

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.ui.components.BackTopBar

/** Settings: scan feedback toggles, permission status, theme, about. */
@Composable
fun SettingsScreen(
    settings: SettingsStore,
    themeLabel: String,
    onBack: () -> Unit,
    onThemes: () -> Unit,
    onAbout: () -> Unit
) {
    val context = LocalContext.current
    var vibrate by remember { mutableStateOf(settings.vibrateOnScan) }
    var sound by remember { mutableStateOf(settings.soundOnScan) }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> cameraGranted = granted }

    val activity = remember(context) { context.findActivityOrNull() }
    DisposableEffect(activity) {
        val lifecycle = (activity as? LifecycleOwner)?.lifecycle ?: return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Scaffold(topBar = { BackTopBar("設置", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            SectionLabel("掃描")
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
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionLabel("權限")
            ListItem(
                headlineContent = { Text("相機權限") },
                supportingContent = {
                    Text(if (cameraGranted) "已授予，掃描可以正常用" else "未授予，掃描前會再問你")
                },
                trailingContent = {
                    if (!cameraGranted) {
                        TextButton(onClick = {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }) { Text("去授權") }
                    }
                },
                modifier = Modifier.clickable(enabled = !cameraGranted) {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            )
            ListItem(
                headlineContent = { Text("相冊與保存") },
                supportingContent = {
                    Text("導入用系統照片選擇器、保存走系統相冊，都不需要額外權限")
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionLabel("外觀")
            ListItem(
                headlineContent = { Text("主題") },
                supportingContent = { Text("當前：$themeLabel，點這裡換") },
                modifier = Modifier.clickable { onThemes() }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionLabel("關於")
            ListItem(
                headlineContent = { Text("版本") },
                supportingContent = { Text("TuxunQR v1.0.0，點這裡看更新記錄") },
                modifier = Modifier.clickable { onAbout() }
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        },
        modifier = Modifier.clickable { onCheckedChange(!checked) }
    )
}

private fun Context.findActivityOrNull(): android.app.Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
