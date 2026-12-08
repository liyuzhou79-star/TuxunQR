@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuxunqr.android.BuildConfig
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.rememberPressScale
import kotlinx.coroutines.launch

/**
 * Small entry under the scan card. Three states (see
 * ClipboardLogic): an image in the clipboard is recognised, plain
 * text prefills the create page, and an empty clipboard greys out.
 */
@Composable
private fun ClipboardEntry(
    kind: com.tuxunqr.android.qr.ClipboardLogic.Kind,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val enabled = kind != com.tuxunqr.android.qr.ClipboardLogic.Kind.NONE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            // Accessibility (v1.0.183): the strip was about
            // 36dp tall (6dp padding around a text line) —
            // under the 48dp touch-target line. The minimum
            // height now guarantees the full target; the
            // content stays centred, so the strip only grows
            // by the missing few dp.
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            if (kind == com.tuxunqr.android.qr.ClipboardLogic.Kind.IMAGE) {
                Icons.Filled.Image
            } else {
                Icons.Filled.ContentPaste
            },
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.size(6.dp))
        Text(
            com.tuxunqr.android.qr.ClipboardLogic.labelFor(kind, lang),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * "Today" card under the three entry cards: today's scan/create
 * counts plus the newest history entry's summary (the wording
 * comes from RecentHistoryLogic, the same place the scan page's
 * recent strip gets it). Tapping it opens the history page with
 * the today time range preselected (a one-shot request, see
 * HistoryNavBus). A null summary (no history at all) renders
 * nothing.
 */
@Composable
private fun TodayCard(
    summary: com.tuxunqr.android.data.TodayCardLogic.TodaySummary,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val latestSummary = remember(summary.latest, lang) {
        com.tuxunqr.android.data.RecentHistoryLogic.summaryFor(
            summary.latest,
            java.text.SimpleDateFormat(
                "MM-dd HH:mm", java.util.Locale.getDefault()
            ).format(java.util.Date(summary.latest.timestamp))
        , lang)
    }
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interactionSource)
    Card(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Today,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    tr("今日", lang),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            if (summary.scansToday == 0 && summary.createsToday == 0) {
                Text(
                    tr("今天還沒有記錄", lang),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    tr("已掃 %s 條 · 已做 %s 條", lang).format(summary.scansToday, summary.createsToday),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (latestSummary != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("最近一條：%s", lang).format(latestSummary.contentPreview),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    latestSummary.metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Home page in the layout fixed by the product owner: icon + name +
 * version on top, a two-line description, then three big entry cards
 * in order: 識別QR / 製作QR / 更多功能. A small clipboard entry sits
 * under the scan card: it recognises a clipboard image, prefills
 * the create page from clipboard text, and greys out when the
 * clipboard holds neither. Below the three cards sits the today
 * card (nothing at all without history); tapping it opens the
 * history page preselected to today.
 */
@Composable
fun HomeScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    onScan: () -> Unit,
    onCreate: () -> Unit,
    onCreateFromClipboard: (String) -> Unit,
    onClipboardImageDecoded: (com.tuxunqr.android.qr.DecodedCode) -> Unit = {},
    onMore: () -> Unit,
    todayCard: com.tuxunqr.android.data.TodayCardLogic.TodaySummary? = null,
    onTodayCard: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Clipboard multi-code picker (v1.0.146): set when a
    // clipboard picture holds two or more codes; the shared
    // picker layer renders over the home page.
    var clipboardPick by remember { mutableStateOf<MultiCodePick?>(null) }
    var clipboardKind by remember {
        mutableStateOf(com.tuxunqr.android.qr.ClipboardLogic.Kind.NONE)
    }

    // Probe only: look at the clip description's MIME types, never
    // at the content. The real read happens after a tap.
    fun refreshClipboard() {
        clipboardKind = try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            if (!cm.hasPrimaryClip()) {
                com.tuxunqr.android.qr.ClipboardLogic.Kind.NONE
            } else {
                val description = cm.primaryClipDescription
                val hasText =
                    description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true
                val hasImage = (0 until (description?.mimeTypeCount ?: 0)).any { i ->
                    description?.getMimeType(i)?.startsWith("image/") == true
                }
                com.tuxunqr.android.qr.ClipboardLogic.kindFor(hasImage, hasText)
            }
        } catch (e: Exception) {
            com.tuxunqr.android.qr.ClipboardLogic.Kind.NONE
        }
    }

    /** Read the clipboard image (tap only) and recognise it. */
    fun recogniseClipboardImage() {
        scope.launch {
            // Null outcome = the picture itself could not be
            // read; otherwise the pair carries the multi-code
            // pass and the single-code chain, routed by
            // MultiPickLogic (v1.0.146: a clipboard picture with
            // two or more codes gets the same picker as gallery
            // import; at most one code keeps the old behaviour,
            // including its two distinct snackbar messages).
            val outcome = kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO
            ) {
                try {
                    val cm = context.getSystemService(
                        Context.CLIPBOARD_SERVICE
                    ) as ClipboardManager
                    val uri = cm.primaryClip?.getItemAt(0)?.uri
                    if (uri == null) {
                        null
                    } else {
                        val source = android.graphics.ImageDecoder.createSource(
                            context.contentResolver, uri
                        )
                        val bitmap = android.graphics.ImageDecoder
                            .decodeBitmap(source) { decoder, info, _ ->
                                val (tw, th) =
                                    com.tuxunqr.android.qr.GalleryImportLogic
                                        .sourceDecodeSize(
                                            info.size.width, info.size.height
                                        )
                                decoder.setTargetSize(tw, th)
                                decoder.allocator =
                                    android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                                decoder.isMutableRequired = false
                            }
                        val multi = com.tuxunqr.android.qr.QrAndroid
                            .decodeBitmapMulti(bitmap)
                        val single =
                            if ((multi?.codes?.size ?: 0) >= 2) null
                            else com.tuxunqr.android.qr.QrAndroid
                                .decodeBitmap(bitmap)
                        multi to single
                    }
                } catch (e: Exception) {
                    null
                }
            }
            when {
                outcome == null -> {
                    com.tuxunqr.android.util.Feedback.error(context)
                    snackbar.showSnackbar(
                        com.tuxunqr.android.qr.ClipboardLogic.unreadableMessage(lang)
                    )
                }
                com.tuxunqr.android.qr.MultiPickLogic.route(
                    outcome.first?.codes?.size ?: 0, outcome.second != null
                ) == com.tuxunqr.android.qr.MultiPickLogic.Route.PICK -> {
                    val multi = outcome.first!!
                    clipboardPick = MultiCodePick(multi.bitmap, multi.codes)
                }
                outcome.second != null ->
                    onClipboardImageDecoded(outcome.second!!)
                else -> {
                    com.tuxunqr.android.util.Feedback.error(context)
                    snackbar.showSnackbar(
                        com.tuxunqr.android.qr.ClipboardLogic.noCodeMessage(lang)
                    )
                }
            }
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshClipboard()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Clipboard tap, shared by both home layouts: an image goes
    // through recognition, text prefills the create page.
    val onClipboardTap: () -> Unit = {
        if (clipboardKind == com.tuxunqr.android.qr.ClipboardLogic.Kind.IMAGE) {
            recogniseClipboardImage()
        } else {
            try {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                if (!clipText.isNullOrBlank()) {
                    onCreateFromClipboard(clipText)
                }
            } catch (e: Exception) {
                // clipboard refused; the entry just stays a no-op
            }
        }
    }
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        if (uiStyle == UiStyle.EXPRESSIVE) {
            ExpressiveHomeLayout(
                onScan = onScan,
                onCreate = onCreate,
                onMore = onMore,
                clipboardKind = clipboardKind,
                onClipboardTap = onClipboardTap,
                todayCard = todayCard,
                onTodayCard = onTodayCard
            )
        } else {
            ClassicHomeLayout(
                onScan = onScan,
                onCreate = onCreate,
                onMore = onMore,
                clipboardKind = clipboardKind,
                onClipboardTap = onClipboardTap,
                todayCard = todayCard,
                onTodayCard = onTodayCard
            )
        }
        androidx.compose.material3.SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        clipboardPick?.let { pick ->
            MultiCodePickLayer(
                bitmap = pick.bitmap,
                codes = pick.codes,
                onPick = { code ->
                    clipboardPick = null
                    onClipboardImageDecoded(code)
                },
                onCancel = { clipboardPick = null }
            )
        }
    }
    androidx.activity.compose.BackHandler(enabled = clipboardPick != null) {
        clipboardPick = null
    }
}

/**
 * Classic home layout (pre-v1.0.266): the user-fixed layout,
 * moved here word for word when the expressive layout was added.
 * Its behaviour is unchanged — it is only routed around when the
 * interface style is EXPRESSIVE.
 */
@Composable
private fun ClassicHomeLayout(
    onScan: () -> Unit,
    onCreate: () -> Unit,
    onMore: () -> Unit,
    clipboardKind: com.tuxunqr.android.qr.ClipboardLogic.Kind,
    onClipboardTap: () -> Unit,
    todayCard: com.tuxunqr.android.data.TodayCardLogic.TodaySummary?,
    onTodayCard: () -> Unit
) {
    val lang = LocalAppLanguage.current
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
            "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Text(
            tr("免費開源的本地掃碼工具，識別都在本機完成。\n", lang) +
                tr("無廣告、無追蹤，掃完就能用。", lang),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        HomeEntryCard(
            icon = Icons.Filled.QrCodeScanner,
            title = tr("識別QR", lang),
            subtitle = tr("相機掃描、相冊導入", lang),
            onClick = onScan
        )
        Spacer(Modifier.height(10.dp))
        ClipboardEntry(
            kind = clipboardKind,
            onClick = onClipboardTap
        )
        Spacer(Modifier.height(16.dp))
        HomeEntryCard(
            icon = Icons.Filled.QrCode2,
            title = tr("製作QR", lang),
            subtitle = tr("文字、網址、WiFi、名片", lang),
            onClick = onCreate
        )
        Spacer(Modifier.height(16.dp))
        HomeEntryCard(
            icon = Icons.Filled.Apps,
            title = tr("更多功能", lang),
            subtitle = tr("歷史記錄、主題、設置、關於", lang),
            onClick = onMore
        )
        if (todayCard != null) {
            Spacer(Modifier.height(16.dp))
            TodayCard(summary = todayCard, onClick = onTodayCard)
        }
        Spacer(Modifier.height(28.dp))
        Text(
            tr("開源軟件 · 本地識別 · 不收集任何數據", lang),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
    }
}

/**
 * Expressive press scale (v1.0.266, Beta sample): 0.97 with an
 * expressive spring, used only by the new home layout. The
 * shared rememberPressScale stays 0.98 for the classic layout
 * and every other page.
 */
@Composable
private fun rememberExpressivePressScale(
    interactionSource: MutableInteractionSource
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "expressivePressScale"
    )
    return scale
}

/**
 * One staggered entrance block for the expressive home page
 * (reworked v1.0.279 for the collapse): same look as before —
 * fade in plus a short rise, 300ms, 60ms more delay per block,
 * runs once when the home page appears — but collapse-proof.
 * The old version drove the entrance through AnimatedVisibility
 * + MutableTransitionState, which folds to zero height after a
 * state change (.274 theme-page lesson, .275 fix). This version
 * lays the content out at full size always and only animates
 * drawing: an Animatable progress drives alpha and a
 * graphicsLayer rise, so even if the animation re-runs the layout
 * can only fade in again, never collapse.
 */
@Composable
private fun ExpressiveEnter(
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
 * Position-aware corner shapes for the home entry group (v1.0.313,
 * Beta sample): the group's outer corners stay extraLarge, the
 * corners where two rows meet go small and flat, so the four rows
 * read as one connected group. Every corner size is taken from
 * the shapes tokens — no hand-written dp corner anywhere. The
 * middle rows use shapes.small as-is.
 */
@Composable
private fun homeGroupTopShape(): Shape = RoundedCornerShape(
    topStart = MaterialTheme.shapes.extraLarge.topStart,
    topEnd = MaterialTheme.shapes.extraLarge.topEnd,
    bottomStart = MaterialTheme.shapes.small.bottomStart,
    bottomEnd = MaterialTheme.shapes.small.bottomEnd
)

@Composable
private fun homeGroupBottomShape(): Shape = RoundedCornerShape(
    topStart = MaterialTheme.shapes.small.topStart,
    topEnd = MaterialTheme.shapes.small.topEnd,
    bottomStart = MaterialTheme.shapes.extraLarge.bottomStart,
    bottomEnd = MaterialTheme.shapes.extraLarge.bottomEnd
)

/**
 * New home page (v1.0.266, Material 3 Expressive 1.5.0; grouped
 * v1.0.313): the same order and content the user fixed — top icon
 * + name + version, two-line description, three big entry cards in
 * order, clipboard strip under the scan card, today card, footer
 * line — redrawn under MaterialExpressiveTheme with the expressive
 * motion scheme, emphasised type, shapes tokens only, staggered
 * entrance and a 0.97 press scale. Since v1.0.313 the three entry
 * cards and the clipboard strip form one connected group (small
 * 「開始」 group title above, 4dp seams inside, big outer corners
 * and small flat adjoining corners); the block rhythm is one
 * steady beat (16dp between blocks, 24dp before the group title).
 * The colour scheme is the app's own current four-theme palette,
 * passed straight through.
 */
@Composable
private fun ExpressiveHomeLayout(
    onScan: () -> Unit,
    onCreate: () -> Unit,
    onMore: () -> Unit,
    clipboardKind: com.tuxunqr.android.qr.ClipboardLogic.Kind,
    onClipboardTap: () -> Unit,
    todayCard: com.tuxunqr.android.data.TodayCardLogic.TodaySummary?,
    onTodayCard: () -> Unit
) {
    val lang = LocalAppLanguage.current
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ExpressiveEnter(0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(16.dp))
                    AppIconImage(96.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "TuxunQR",
                        style = MaterialTheme.typography.displaySmallEmphasized
                    )
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ExpressiveEnter(1) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        tr("免費開源的本地掃碼工具，識別都在本機完成。\n", lang) +
                            tr("無廣告、無追蹤，掃完就能用。", lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            ExpressiveEnter(2) {
                Column {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        tr("開始", lang),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    ExpressiveHomeEntryCard(
                        icon = Icons.Filled.QrCodeScanner,
                        title = tr("識別QR", lang),
                        subtitle = tr("相機掃描、相冊導入", lang),
                        onClick = onScan,
                        shape = homeGroupTopShape()
                    )
                }
            }
            ExpressiveEnter(3) {
                Column {
                    Spacer(Modifier.height(4.dp))
                    ExpressiveClipboardEntry(
                        kind = clipboardKind,
                        onClick = onClipboardTap
                    )
                }
            }
            ExpressiveEnter(4) {
                Column {
                    Spacer(Modifier.height(4.dp))
                    ExpressiveHomeEntryCard(
                        icon = Icons.Filled.QrCode2,
                        title = tr("製作QR", lang),
                        subtitle = tr("文字、網址、WiFi、名片", lang),
                        onClick = onCreate,
                        shape = MaterialTheme.shapes.small
                    )
                    Spacer(Modifier.height(4.dp))
                    ExpressiveHomeEntryCard(
                        icon = Icons.Filled.Apps,
                        title = tr("更多功能", lang),
                        subtitle = tr("歷史記錄、主題、設置、關於", lang),
                        onClick = onMore,
                        shape = homeGroupBottomShape()
                    )
                }
            }
            if (todayCard != null) {
                ExpressiveEnter(5) {
                    Column {
                        Spacer(Modifier.height(16.dp))
                        ExpressiveTodayCard(summary = todayCard, onClick = onTodayCard)
                    }
                }
            }
            ExpressiveEnter(6) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        tr("開源軟件 · 本地識別 · 不收集任何數據", lang),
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

/**
 * Expressive version of the home entry card: same content and
 * order as the classic card, but with the expressive extra-large
 * shape token, emphasised title type and a 0.97 press scale.
 * Since v1.0.313 the card takes its shape from the entry group:
 * the group's first row keeps the extraLarge top corners and
 * small bottom corners, middle rows go all small, the last row
 * keeps the extraLarge bottom corners — the default (a lone
 * card) is extraLarge all round.
 */
@Composable
private fun ExpressiveHomeEntryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    shape: Shape = MaterialTheme.shapes.extraLarge
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource)
    Card(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        shape = shape,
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
                    style = MaterialTheme.typography.titleLargeEmphasized,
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

/**
 * Expressive version of the clipboard strip: same three states
 * and the same tap routing as the classic strip, but the row
 * cross-fades between states with AnimatedContent instead of
 * swapping silently. Since v1.0.313 the strip is no longer a bare
 * floating line: it sits in a slim surfaceContainerLow card (all
 * small corners — it is a middle row of the home entry group),
 * so it reads as part of the group instead of a stray line. The
 * row itself is unchanged: centred icon + text, 48dp minimum
 * touch height, greyed out and untappable when the clipboard
 * holds neither an image nor text.
 */
@Composable
private fun ExpressiveClipboardEntry(
    kind: com.tuxunqr.android.qr.ClipboardLogic.Kind,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
    AnimatedContent(
        targetState = kind,
        label = "clipboardKind"
    ) { currentKind ->
        val enabled = currentKind != com.tuxunqr.android.qr.ClipboardLogic.Kind.NONE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.38f)
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled) {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    onClick()
                }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                if (currentKind == com.tuxunqr.android.qr.ClipboardLogic.Kind.IMAGE) {
                    Icons.Filled.Image
                } else {
                    Icons.Filled.ContentPaste
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.size(6.dp))
            Text(
                com.tuxunqr.android.qr.ClipboardLogic.labelFor(
                    currentKind, LocalAppLanguage.current
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
    }
}

/**
 * Expressive version of the today card: same counts and latest
 * entry as the classic card, with the expressive extra-large
 * shape token, emphasised title type and a 0.97 press scale.
 */
@Composable
private fun ExpressiveTodayCard(
    summary: com.tuxunqr.android.data.TodayCardLogic.TodaySummary,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val latestSummary = remember(summary.latest, lang) {
        com.tuxunqr.android.data.RecentHistoryLogic.summaryFor(
            summary.latest,
            java.text.SimpleDateFormat(
                "MM-dd HH:mm", java.util.Locale.getDefault()
            ).format(java.util.Date(summary.latest.timestamp))
        , lang)
    }
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource)
    Card(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Today,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    tr("今日", lang),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            if (summary.scansToday == 0 && summary.createsToday == 0) {
                Text(
                    tr("今天還沒有記錄", lang),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    tr("已掃 %s 條 · 已做 %s 條", lang).format(summary.scansToday, summary.createsToday),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (latestSummary != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("最近一條：%s", lang).format(latestSummary.contentPreview),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    latestSummary.metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HomeEntryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interactionSource)
    Card(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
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
