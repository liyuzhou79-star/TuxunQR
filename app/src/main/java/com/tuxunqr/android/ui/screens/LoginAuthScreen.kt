@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.util.Actions
import com.tuxunqr.android.util.Feedback
import kotlinx.coroutines.launch

/**
 * 登錄授權碼說明頁 (v1.0.121): a login-authorisation code gets
 * this page instead of the normal result page. It says plainly
 * that TuxunQR cannot finish the login, explains why in one
 * everyday metaphor, and points at the one route that works —
 * the platform's own app, with the camera. The only content
 * actions are copying the raw content and reading it; nothing
 * here may look like it could complete a login. When the entry
 * is backed by a history record, the same 「這條記錄」 pin/note
 * group the result page shows is offered too (v1.0.161) — those
 * act on the record, not on the login.
 */
@Composable
fun LoginAuthScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    content: ScanContent.LoginAuth,
    onBack: () -> Unit,
    onScanAgain: () -> Unit,
    /** The backing history entry's note; null hides the record
     *  group entirely (same gate as the result page). */
    note: String? = null,
    onNoteChange: (String) -> Unit = {},
    /** The backing entry's pinned state; null hides the record
     *  group entirely (same gate as the result page). */
    pinned: Boolean? = null,
    onPinnedChange: (Boolean) -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val platform = content.platform
    // Display name in the app language (v1.0.224): detect()
    // returns Traditional names, and the table carries the
    // Simplified / English forms — the raw name must never be
    // shown. The raw name is still the lookup key for the
    // package map below.
    val platformName = tr(platform, lang)
    // "Open the app" is offered only when the platform's own app
    // is actually installed (v1.0.125). It launches the app
    // itself and hands over nothing — the confirm step still
    // happens in there, with its own scanner.
    val appPackage = remember(platform) {
        com.tuxunqr.android.qr.LoginAuthLogic.appPackageName(platform)
    }
    val appInstalled = remember(appPackage) {
        appPackage?.let { pkg ->
            try {
                context.packageManager
                    .getLaunchIntentForPackage(pkg) != null
            } catch (e: Exception) {
                false
            }
        } == true
    }
    /**
     * Classic login-authorisation page (v1.0.277 and earlier): the Scaffold
     * block moved out of the LoginAuthScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicLoginLayout() {
        Scaffold(
            topBar = { BackTopBar(tr("登錄授權碼", lang), onBack) },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    tr("這是%s的登錄授權碼", lang).format(platformName),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    tr("這個我們辦不了。", lang),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            tr("為什麼辦不了", lang),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("打個比方：這個碼是一張一次性的門票。掃門票只能走到門口，", lang) +
                                tr("最後點「確認登錄」那一下，還要刷你的身份證——", lang) +
                                tr("你的身份證只存在%s的 App 裡面。", lang).format(platformName) +
                                tr("別的 App 拿不到它，也變不出一張來，", lang) +
                                tr("所以不管用哪個 App 掃，都會卡在最後這一步。", lang) +
                                tr("這不是碼壞了，是規矩就這樣。", lang),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            tr("該怎麼辦", lang),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("打開%s，用它裡面的掃一掃，", lang).format(platformName) +
                                tr("對著原來的碼、用攝像頭掃一次，就能確認登錄。", lang),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            tr("這類碼一般只管用很短時間，截圖存久了會作廢；要掃就趁早。", lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                RawContentCard(raw = content.raw)
                val copyAction: () -> Unit = {
                    Feedback.lightTap(context)
                    Actions.copyText(
                        context, content.raw,
                        com.tuxunqr.android.qr.ClipboardLogic
                            .isSensitive(content)
                    )
                    scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                }
                if (appInstalled && appPackage != null) {
                    Button(
                        onClick = {
                            Feedback.lightTap(context)
                            if (!Actions.openApp(context, appPackage)) {
                                scope.launch {
                                    snackbar.showSnackbar(
                                        tr("打開失敗，請手動打開%s", lang).format(platformName)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 4.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(
                            tr("打開%s", lang).format(platformName),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    OutlinedButton(
                        onClick = copyAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 4.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(
                            tr("複製內容", lang),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    Button(
                        onClick = copyAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 4.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(
                            tr("複製內容", lang),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                // The backing record's pin/note group (v1.0.161):
                // the same shared card the result page uses, so a
                // login entry reached from history offers the same
                // record furniture as every other entry. Either
                // section alone still gets the card; neither means
                // no card at all.
                if (pinned != null || note != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = androidx.compose.material3.CardDefaults
                            .cardColors(
                                containerColor =
                                    MaterialTheme.colorScheme.surfaceContainerLow
                            )
                    ) {
                        Column {
                            Text(
                                tr("這條記錄", lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 16.dp, top = 16.dp, end = 16.dp
                                )
                            )
                            if (pinned != null) {
                                com.tuxunqr.android.ui.components.PinSection(
                                    pinned = pinned,
                                    bare = true,
                                    onToggle = { now ->
                                        onPinnedChange(now)
                                        scope.launch {
                                            snackbar.showSnackbar(
                                                if (now) tr("已置頂", lang) else tr("已取消置頂", lang)
                                            )
                                        }
                                    }
                                )
                            }
                            if (pinned != null && note != null) {
                                androidx.compose.material3.HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            if (note != null) {
                                com.tuxunqr.android.ui.components.NoteSection(
                                    note = note,
                                    bare = true,
                                    onSave = { saved ->
                                        onNoteChange(saved)
                                        scope.launch {
                                            snackbar.showSnackbar(
                                                if (saved.isBlank()) {
                                                    tr("備註已清除", lang)
                                                } else {
                                                    tr("備註已保存", lang)
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        Feedback.lightTap(context)
                        onScanAgain()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(vertical = 4.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Text(tr("返回掃描", lang), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    /**
     * New login-authorisation page (v1.0.278, Material 3 Expressive
     * 1.5.0): the same order and content the user fixed — the title,
     * the two explain cards, the fold-away raw content, the open /
     * copy buttons, the record group when backed by a history entry,
     * and the back-to-scan button — redrawn under
     * MaterialExpressiveTheme with the expressive motion scheme,
     * emphasised titles, extra-large card shapes and buttons on
     * ButtonDefaults.shapes(), with a staggered entrance across
     * six blocks. The colour scheme is the app's own current
     * four-theme palette, passed straight through. The nine-platform
     * table and the package map (LoginAuthLogic) are untouched; the
     * "open the app" button still only launches the platform's own
     * app and hands over nothing. The raw card's expand / collapse
     * (AnimatedVisibility inside RawContentCard) is content
     * behaviour and is untouched — only the entrance changes.
     */
    @Composable
    fun ExpressiveLoginLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(
                topBar = { BackTopBar(tr("登錄授權碼", lang), onBack, expressive = true) },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveLoginEnter(0) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                tr("這是%s的登錄授權碼", lang).format(platformName),
                                style = MaterialTheme.typography.headlineSmallEmphasized
                            )
                            Text(
                                tr("這個我們辦不了。", lang),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    // The two explainer cards are one group
                    // (v1.0.323): "why it cannot be done" then
                    // "what to do" — a two-step explanation, so
                    // they join with a 4dp seam and positional
                    // corners (same grouping language as the
                    // settings rows in .317 and the FAQ groups
                    // in .320), instead of two separate cards
                    // at 12dp. Card colours, padding and text
                    // ranks are untouched.
                    ExpressiveLoginEnter(1) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = com.tuxunqr.android.ui.components.settingsGroupTopShape()
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        tr("為什麼辦不了", lang),
                                        style = MaterialTheme.typography.titleMediumEmphasized
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        tr("打個比方：這個碼是一張一次性的門票。掃門票只能走到門口，", lang) +
                                            tr("最後點「確認登錄」那一下，還要刷你的身份證——", lang) +
                                            tr("你的身份證只存在%s的 App 裡面。", lang).format(platformName) +
                                            tr("別的 App 拿不到它，也變不出一張來，", lang) +
                                            tr("所以不管用哪個 App 掃，都會卡在最後這一步。", lang) +
                                            tr("這不是碼壞了，是規矩就這樣。", lang),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = com.tuxunqr.android.ui.components.settingsGroupBottomShape()
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        tr("該怎麼辦", lang),
                                        style = MaterialTheme.typography.titleMediumEmphasized
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        tr("打開%s，用它裡面的掃一掃，", lang).format(platformName) +
                                            tr("對著原來的碼、用攝像頭掃一次，就能確認登錄。", lang),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        tr("這類碼一般只管用很短時間，截圖存久了會作廢；要掃就趁早。", lang),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    ExpressiveLoginEnter(2) {
                        RawContentCard(raw = content.raw, expressive = true)
                    }
                    val copyAction: () -> Unit = {
                        Feedback.lightTap(context)
                        Actions.copyText(
                            context, content.raw,
                            com.tuxunqr.android.qr.ClipboardLogic
                                .isSensitive(content)
                        )
                        scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                    }
                    ExpressiveLoginEnter(3) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (appInstalled && appPackage != null) {
                                Button(
                                    onClick = {
                                        Feedback.lightTap(context)
                                        if (!Actions.openApp(context, appPackage)) {
                                            scope.launch {
                                                snackbar.showSnackbar(
                                                    tr("打開失敗，請手動打開%s", lang).format(platformName)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text(
                                        tr("打開%s", lang).format(platformName),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = copyAction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text(
                                        tr("複製內容", lang),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            } else {
                                Button(
                                    onClick = copyAction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text(
                                        tr("複製內容", lang),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                    // The backing record's pin/note group (v1.0.161):
                    // the same shared card the result page uses, so a
                    // login entry reached from history offers the same
                    // record furniture as every other entry. Either
                    // section alone still gets the card; neither means
                    // no card at all. The gate sits OUTSIDE the
                    // entrance block (v1.0.291): the outer Column is
                    // spacedBy(12.dp), so an empty entrance Box would
                    // still take 12dp on each side and the gap above
                    // "back to scan" would come out 24dp against the
                    // classic 12dp when there is no backing record.
                    // With the gate outside, no record means no block
                    // at all — exactly like the classic layout.
                    if (pinned != null || note != null) {
                        ExpressiveLoginEnter(4) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = androidx.compose.material3.CardDefaults
                                    .cardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                            ) {
                                Column {
                                    Text(
                                        tr("這條記錄", lang),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            start = 16.dp, top = 16.dp, end = 16.dp
                                        )
                                    )
                                    if (pinned != null) {
                                        com.tuxunqr.android.ui.components.PinSection(
                                            pinned = pinned,
                                            bare = true,
                                            expressive = true,
                                            onToggle = { now ->
                                                onPinnedChange(now)
                                                scope.launch {
                                                    snackbar.showSnackbar(
                                                        if (now) tr("已置頂", lang) else tr("已取消置頂", lang)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                    if (pinned != null && note != null) {
                                        androidx.compose.material3.HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                    if (note != null) {
                                        com.tuxunqr.android.ui.components.NoteSection(
                                            note = note,
                                            bare = true,
                                            expressive = true,
                                            onSave = { saved ->
                                                onNoteChange(saved)
                                                scope.launch {
                                                    snackbar.showSnackbar(
                                                        if (saved.isBlank()) {
                                                            tr("備註已清除", lang)
                                                        } else {
                                                            tr("備註已保存", lang)
                                                        }
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ExpressiveLoginEnter(5) {
                        OutlinedButton(
                            onClick = {
                                Feedback.lightTap(context)
                                onScanAgain()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(tr("返回掃描", lang), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveLoginLayout()
    } else {
        ClassicLoginLayout()
    }
}

/**
 * Staggered entrance for one login-page block (v1.0.278):
 * same look as the other M3E pages — fade in plus a short rise,
 * 300ms, 60ms more delay per block, runs once when the login page
 * opens — but collapse-proof. The v1.0.274 theme page drove
 * its entrance through AnimatedVisibility + MutableTransitionState
 * and folded to zero height after a state change on the user's
 * phone (.275 fix); this helper lays the content out at full
 * size always and only animates drawing, so it can never fold.
 * Blocks with several direct children (0: two title lines, 3:
 * the open/copy button if/else) wrap them in one Column first:
 * a Box stacks multiple children one on top of the other, so
 * unwrapped children would all pile at the top-left (.277 FAQ
 * precedent). The AnimatedVisibility inside RawContentCard is
 * different: it is the raw content's own expand/collapse,
 * content behaviour, and stays exactly as it was.
 */
@Composable
private fun ExpressiveLoginEnter(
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


/** The raw payload, folded away by default: for people who want
 *  to see exactly what the code carries. Same expand motion as
 *  the FAQ and changelog cards. */
@Composable
private fun RawContentCard(
    raw: String,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300),
        label = "loginAuthChevron"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = if (expressive) MaterialTheme.shapes.extraLarge
        else MaterialTheme.shapes.large
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp)
                    // Accessibility (v1.0.183): the header is one
                    // merged stop announcing its title with the
                    // expanded state (its 56dp height already met
                    // the touch-target line); the chevron is
                    // decorative now.
                    .semantics(mergeDescendants = true) {
                        contentDescription =
                            tr("原始內容", lang) +
                                if (expanded) tr("，已展開", lang) else tr("，已收起", lang)
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    tr("原始內容", lang),
                    style = if (expressive) MaterialTheme.typography.titleMediumEmphasized
                    else MaterialTheme.typography.titleMedium,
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
                enter = expandVertically(animationSpec = tween(300)) +
                    fadeIn(animationSpec = tween(300)),
                exit = shrinkVertically(animationSpec = tween(300)) +
                    fadeOut(animationSpec = tween(300))
            ) {
                Text(
                    raw,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(
                        start = 16.dp, end = 16.dp, bottom = 16.dp
                    )
                )
            }
        }
    }
}
