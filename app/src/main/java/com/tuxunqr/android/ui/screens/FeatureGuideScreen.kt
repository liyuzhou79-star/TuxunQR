package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.FeatureGuide
import com.tuxunqr.android.data.GuideEntry
import com.tuxunqr.android.ui.components.BackTopBar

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
    onBack: () -> Unit,
    onTarget: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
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

@Composable
private fun GuideEntryCard(
    entry: GuideEntry,
    icon: ImageVector,
    onTarget: (String) -> Unit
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
                Text(tr(entry.title, lang), style = MaterialTheme.typography.titleMedium)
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
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) { content() }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = colors
        ) { content() }
    }
}
