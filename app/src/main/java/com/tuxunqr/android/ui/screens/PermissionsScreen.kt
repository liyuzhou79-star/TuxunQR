@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuxunqr.android.data.PermissionActionLogic
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.SettingsRowCard
import com.tuxunqr.android.ui.components.settingsGroupBottomShape
import com.tuxunqr.android.ui.components.settingsGroupTopShape
import com.tuxunqr.android.util.PermissionCatalog

private fun isGranted(context: android.content.Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** Recompute [refresh] whenever the app comes back to the foreground. */
@Composable
private fun RefreshOnResume(refresh: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun ExpressivePermissionsEnter(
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
 * First-launch permission step (after the theme pick, shown once):
 * the runtime permissions are listed with a plain-language reason
 * before anything is asked, then the system prompts come one by
 * one. Since v1.0.70 the camera is the only runtime permission, so
 * the list is one card and the copy says exactly that (v1.0.72).
 * Declining is remembered — the app never nags twice.
 */
@Composable
fun PermissionIntroScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    settings: SettingsStore,
    onDone: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val runtimeEntries = remember(lang) {
        PermissionCatalog.entries(language = lang).filter { it.runtimePermission != null }
    }
    var statuses by remember {
        mutableStateOf(runtimeEntries.associate { it.runtimePermission!! to isGranted(context, it.runtimePermission!!) })
    }
    fun refresh() {
        statuses = runtimeEntries.associate {
            it.runtimePermission!! to isGranted(context, it.runtimePermission!!)
        }
    }
    RefreshOnResume { refresh() }

    fun finish() {
        settings.permissionsIntroDone = true
        onDone()
    }

    var queue by remember { mutableStateOf<List<String>>(emptyList()) }
    var asking by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val current = queue.firstOrNull()
        if (current != null) {
            if (!granted) {
                settings.declinedPermissions = settings.declinedPermissions + current
            }
            val rest = queue.drop(1)
            queue = rest
            refresh()
            if (rest.isEmpty()) {
                asking = false
                finish()
            }
        }
    }
    // State-driven chain: whenever the queue head changes while we
    // are asking, fire the system prompt for it. (The launcher cannot
    // reference itself inside its own result callback.)
    LaunchedEffect(queue, asking) {
        if (asking && queue.isNotEmpty()) {
            launcher.launch(queue.first())
        }
    }

    /**
     * Staggered entrance for one permission-intro block
     * (v1.0.282): same look as the other M3E pages — fade in
     * plus a short rise, 300ms, 60ms more delay per block,
     * runs once when the permission page opens — but
     * collapse-proof. The v1.0.274 theme page drove its
     * entrance through AnimatedVisibility +
     * MutableTransitionState and folded to zero height after a
     * state change on the user's phone (.275 fix); this helper
     * lays the content out at full size always and only
     * animates drawing, so it can never fold. Blocks 0, 1
     * and 2 all wrap their content in a Column first (a Box
     * stacks multiple children on top of each other); block
     * 2 is the button group (grant Button + skip TextButton,
     * 4dp apart, v1.0.326). This is a local fun inside
     * PermissionIntroScreen, declared before the two layouts
     * that use it — a Kotlin local fun must be declared
     * before any lambda that references it.
     */
    @Composable
    fun ExpressivePermissionIntroEnter(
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
     * Classic permission-intro page (v1.0.281 and earlier): the
     * Column block moved out of the PermissionIntroScreen body
     * verbatim, re-indented +4 (the old Column sat at 4 spaces
     * in the screen body; this local layout fun sits at 4 and
     * its Column at 8). Nothing in it changed. State and
     * callbacks are captured from the enclosing screen body.
     */
    @Composable
    fun ClassicPermissionIntroLayout() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            AppIconImage(72.dp)
            Spacer(Modifier.height(14.dp))
            Text(tr("先授權相機", lang), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                tr("掃碼要用相機，所以先問你這一次。其他功能不用授權：從相冊挑圖走系統照片選擇器，你選哪張就只看哪張；存圖、震動、連 WiFi 都是系統自動給。不想給可以跳過，之後要用掃描時會再問你。", lang),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            runtimeEntries.forEach { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    ListItem(
                        headlineContent = { Text(entry.title) },
                        supportingContent = { Text(entry.description) },
                        trailingContent = {
                            val granted = statuses[entry.runtimePermission] == true
                            Text(
                                if (granted) tr("已授權", lang) else tr("未授權", lang),
                                color = if (granted) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    val missing = com.tuxunqr.android.data.FirstLaunchLogic
                        .pendingRequests(
                            PermissionCatalog.runtimePermissions(),
                            statuses.filterValues { it }.keys
                        )
                    if (missing.isEmpty()) {
                        finish()
                    } else {
                        queue = missing
                        asking = true
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text(tr("授權相機", lang), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = { finish() }) {
                Text(tr("先跳過，進主頁", lang))
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    /**
     * New permission-intro page (v1.0.282, Material 3 Expressive
     * 1.5.0): the same order and content the user fixed — the
     * app icon, the "先授權相機" title, the description, the one
     * permission card, and the grant / skip buttons — redrawn
     * under MaterialExpressiveTheme with the expressive motion
     * scheme, an emphasised title, the card on extraLarge, and
     * both buttons on ButtonDefaults.shapes(), with a staggered
     * entrance across four blocks. The colour scheme is the
     * app's own current four-theme palette, passed straight
     * through. The permission-queue chain, the declined list,
     * the finish() order (permissionsIntroDone first, then
     * onDone), and all haptics follow the old page exactly.
     * The outer Column carries the 12dp block gaps
     * (spacedBy, one count only) and a 16dp margin; the
     * grant / skip buttons sit in one Enter block, 4dp
     * apart (v1.0.326); the tail Spacer stays 16dp.
     */
    @Composable
    fun ExpressivePermissionIntroLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressivePermissionIntroEnter(0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIconImage(72.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(tr("先授權相機", lang), style = MaterialTheme.typography.headlineMediumEmphasized)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("掃碼要用相機，所以先問你這一次。其他功能不用授權：從相冊挑圖走系統照片選擇器，你選哪張就只看哪張；存圖、震動、連 WiFi 都是系統自動給。不想給可以跳過，之後要用掃描時會再問你。", lang),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ExpressivePermissionIntroEnter(1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        runtimeEntries.forEach { entry ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                ListItem(
                                    headlineContent = { Text(entry.title) },
                                    supportingContent = { Text(entry.description) },
                                    trailingContent = {
                                        val granted = statuses[entry.runtimePermission] == true
                                        Text(
                                            if (granted) tr("已授權", lang) else tr("未授權", lang),
                                            color = if (granted) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                ExpressivePermissionIntroEnter(2) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                val missing = com.tuxunqr.android.data.FirstLaunchLogic
                                    .pendingRequests(
                                        PermissionCatalog.runtimePermissions(),
                                        statuses.filterValues { it }.keys
                                    )
                                if (missing.isEmpty()) {
                                    finish()
                                } else {
                                    queue = missing
                                    asking = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(tr("授權相機", lang), style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = { finish() }
                        ) {
                            Text(tr("先跳過，進主頁", lang))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressivePermissionIntroLayout()
    } else {
        ClassicPermissionIntroLayout()
    }
}

/** Settings → 權限: the whole catalogue with live status per item. */
@Composable
fun PermissionsSettingsScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    settings: SettingsStore,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val entries = remember(lang) { PermissionCatalog.entries(language = lang) }
    var statuses by remember {
        mutableStateOf(
            entries.mapNotNull { it.runtimePermission }
                .associateWith { isGranted(context, it) }
        )
    }
    fun refresh() {
        statuses = entries.mapNotNull { it.runtimePermission }
            .associateWith { isGranted(context, it) }
    }
    RefreshOnResume { refresh() }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    var pendingPermission by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val asked = pendingPermission
        if (asked != null && !granted) {
            settings.declinedPermissions = settings.declinedPermissions + asked
        }
        pendingPermission = null
        refresh()
    }


    @Composable
    fun ClassicPermissionsLayout() {
        Scaffold(topBar = { BackTopBar(tr("權限", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    tr("這個 App 用到的權限都在這裡。寫著「系統自動給」的裝上就有，不用你管。", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                entries.forEach { entry ->
                    val permission = entry.runtimePermission
                    if (permission == null) {
                        ListItem(
                            headlineContent = { Text(entry.title) },
                            supportingContent = { Text(entry.description) },
                            trailingContent = {
                                Text(
                                    entry.autoNote,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    } else {
                        val granted = statuses[permission] == true
                        val declined = settings.declinedPermissions.contains(permission)
                        ListItem(
                            headlineContent = { Text(entry.title) },
                            supportingContent = {
                                Text(
                                    when {
                                        granted -> tr("已授權。%s", lang).format(entry.description)
                                        declined -> tr("你之前拒絕過，要用得去系統設置裡開。%s", lang).format(entry.description)
                                        else -> tr("未授權。%s", lang).format(entry.description)
                                    }
                                )
                            },
                            trailingContent = {
                                when (PermissionActionLogic.actionFor(granted, declined)) {
                                    PermissionActionLogic.Action.NONE -> Text(
                                        tr("已授權", lang),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    PermissionActionLogic.Action.SETTINGS_ONLY ->
                                        TextButton(onClick = { openAppSettings() }) {
                                            Text(tr("去系統設置", lang))
                                        }
                                    PermissionActionLogic.Action.REQUEST_AND_SETTINGS -> Column(
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        TextButton(onClick = {
                                            pendingPermission = permission
                                            launcher.launch(permission)
                                        }) { Text(tr("去授權", lang)) }
                                        TextButton(onClick = { openAppSettings() }) {
                                            Text(
                                                tr("去系統設置", lang),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    @Composable
    fun ExpressivePermissionsLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("權限", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ExpressivePermissionsEnter(0) {
                        Text(
                            tr("這個 App 用到的權限都在這裡。寫著「系統自動給」的裝上就有，不用你管。", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    ExpressivePermissionsEnter(1) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            entries.forEachIndexed { index, entry ->
                                val rowShape = when {
                                    entries.size == 1 -> MaterialTheme.shapes.extraLarge
                                    index == 0 -> settingsGroupTopShape()
                                    index == entries.lastIndex -> settingsGroupBottomShape()
                                    else -> MaterialTheme.shapes.small
                                }
                                SettingsRowCard(rowShape) {
                                    val permission = entry.runtimePermission
                                    if (permission == null) {
                                        ListItem(
                                            headlineContent = { Text(entry.title) },
                                            supportingContent = { Text(entry.description) },
                                            trailingContent = {
                                                Text(
                                                    entry.autoNote,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        )
                                    } else {
                                        val granted = statuses[permission] == true
                                        val declined = settings.declinedPermissions.contains(permission)
                                        ListItem(
                                            headlineContent = { Text(entry.title) },
                                            supportingContent = {
                                                Text(
                                                    when {
                                                        granted -> tr("已授權。%s", lang).format(entry.description)
                                                        declined -> tr("你之前拒絕過，要用得去系統設置裡開。%s", lang).format(entry.description)
                                                        else -> tr("未授權。%s", lang).format(entry.description)
                                                    }
                                                )
                                            },
                                            trailingContent = {
                                                when (PermissionActionLogic.actionFor(granted, declined)) {
                                                    PermissionActionLogic.Action.NONE -> Text(
                                                        tr("已授權", lang),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    PermissionActionLogic.Action.SETTINGS_ONLY ->
                                                        TextButton(
                                                            shapes = ButtonDefaults.shapes(),
                                                            onClick = { openAppSettings() }) {
                                                            Text(tr("去系統設置", lang))
                                                        }
                                                    PermissionActionLogic.Action.REQUEST_AND_SETTINGS -> Column(
                                                        horizontalAlignment = Alignment.End
                                                    ) {
                                                        TextButton(
                                                            shapes = ButtonDefaults.shapes(),
                                                            onClick = {
                                                            pendingPermission = permission
                                                            launcher.launch(permission)
                                                        }) { Text(tr("去授權", lang)) }
                                                        TextButton(
                                                            shapes = ButtonDefaults.shapes(),
                                                            onClick = { openAppSettings() }) {
                                                            Text(
                                                                tr("去系統設置", lang),
                                                                style = MaterialTheme.typography.labelMedium
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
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
        ExpressivePermissionsLayout()
    } else {
        ClassicPermissionsLayout()
    }
}
