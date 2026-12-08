@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.GuideEntry
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.settingsGroupBottomShape
import com.tuxunqr.android.ui.components.settingsGroupTopShape

/** One icon per guide group, in [FeatureGuide.GROUPS] order. */
private fun groupIcon(index: Int): ImageVector = when (index) {
    0 -> Icons.Filled.QrCodeScanner
    1 -> Icons.Filled.QrCode2
    2 -> Icons.Filled.History
    else -> Icons.Filled.Apps
}

/**
 * Feature guide: every major feature from [FeatureGuide],
 * grouped, one plain line each. Entries whose feature has a
 * page of its own carry an arrow and jump straight there;
 * the rest are information-only rows.
 */
@Composable
fun FeatureGuideScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    onBack: () -> Unit,
    onTarget: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    /**
     * Classic guide page (v1.0.275 and earlier): the Scaffold
     * block moved out of the FeatureGuideScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicGuideLayout() {
        Scaffold(topBar = { BackTopBar(tr("功能導覽", lang), onBack) }) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    tr("主要功能都在這裡，能直達的點一下就過去。", lang),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FeatureGuide.GROUPS.forEachIndexed { index, group ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(group.title, lang),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    group.entries.forEach { entry ->
                        GuideEntryCard(
                            entry = entry,
                            icon = groupIcon(index),
                            onTarget = onTarget
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    /**
     * New guide page (v1.0.276, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — an intro line
     * plus four groups with 25 entries — redrawn under
     * MaterialExpressiveTheme with the expressive motion scheme,
     * emphasised titles, extra-large card shapes and a staggered
     * entrance (one block per group, not one per entry, so the
     * entrance never fights card presses or scrolling). The colour
     * scheme is the app's own current four-theme palette, passed
     * straight through. This page has no Button / TextButton at
     * all (the entries are Card onClick), so there is no shapes()
     * call to make.
     */
    @Composable
    fun ExpressiveGuideLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("功能導覽", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveGuideEnter(0) {
                        Text(
                            tr("主要功能都在這裡，能直達的點一下就過去。", lang),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FeatureGuide.GROUPS.forEachIndexed { index, group ->
                        ExpressiveGuideEnter(index + 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    tr(group.title, lang),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                group.entries.forEachIndexed { entryIndex, entry ->
                                    val cardShape = when {
                                        group.entries.size == 1 -> MaterialTheme.shapes.extraLarge
                                        entryIndex == 0 -> settingsGroupTopShape()
                                        entryIndex == group.entries.lastIndex -> settingsGroupBottomShape()
                                        else -> MaterialTheme.shapes.small
                                    }
                                    GuideEntryCard(
                                        entry = entry,
                                        icon = groupIcon(index),
                                        onTarget = onTarget,
                                        expressive = true,
                                        shape = cardShape
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveGuideLayout()
    } else {
        ClassicGuideLayout()
    }
}

/**
 * Staggered entrance for one guide-page block (v1.0.276):
 * same look as the other M3E pages — fade in plus a short rise,
 * 300ms, 60ms more delay per block, runs once when the guide
 * page opens — but collapse-proof. The v1.0.274 theme page drove
 * its entrance through AnimatedVisibility + MutableTransitionState
 * and folded to zero height after a state change on the user's
 * phone (.275 fix); this helper lays the content out at full
 * size always and only animates drawing, so it can never fold.
 */
@Composable
private fun ExpressiveGuideEnter(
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

@Composable
private fun GuideEntryCard(
    entry: GuideEntry,
    icon: ImageVector,
    onTarget: (String) -> Unit,
    expressive: Boolean = false,
    shape: Shape? = null
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val target = entry.target
    val colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    )
    val content: @Composable () -> Unit = {
        ListItem(
            headlineContent = {
                Text(
                    tr(entry.title, lang),
                    style = if (expressive) MaterialTheme.typography.titleMediumEmphasized
                    else MaterialTheme.typography.titleMedium
                )
            },
            supportingContent = { Text(tr(entry.blurb, lang)) },
            leadingContent = { Icon(icon, contentDescription = null) },
            trailingContent = if (target != null) {
                {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = tr("前往%s", lang).format(tr(entry.title, lang))
                    )
                }
            } else {
                null
            }
        )
    }
    if (target != null) {
        Card(
            onClick = {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onTarget(target)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = shape ?: if (expressive) MaterialTheme.shapes.extraLarge
            else MaterialTheme.shapes.large,
            colors = colors
        ) { content() }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = shape ?: if (expressive) MaterialTheme.shapes.extraLarge
            else MaterialTheme.shapes.large,
            colors = colors
        ) { content() }
    }
}
