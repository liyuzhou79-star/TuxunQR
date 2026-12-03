package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.ui.components.BackTopBar

/**
 * 常見問題: fully offline Q&A. Each entry is a collapsible card
 * (same interaction as the changelog cards); the data lives in
 * [Faq], this page only renders it.
 */
@Composable
fun FaqScreen(onBack: () -> Unit) {
    val lang = LocalAppLanguage.current
    Scaffold(topBar = { BackTopBar(tr("常見問題", lang), onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                tr("都是離線內容，不用聯網就能看。點問題展開答案。", lang),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Faq.ENTRIES.forEach { entry ->
                FaqCard(
                    question = tr(entry.question, lang),
                    answer = tr(entry.answer, lang),
                    stateKey = entry.question
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FaqCard(question: String, answer: String, stateKey: String) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by remember(stateKey) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300),
        label = "faqChevron"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // Accessibility (v1.0.183): the bare text
                    // line was a ~24dp tap strip and the expand
                    // state lived only on the chevron image, so a
                    // screen reader met an unnamed clickable and
                    // a detached "展開" image. The header is now
                    // at least 48dp tall and one merged stop that
                    // announces the question with its state; the
                    // chevron is decorative.
                    .heightIn(min = 48.dp)
                    .clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        expanded = !expanded
                    }
                    .semantics(mergeDescendants = true) {
                        contentDescription =
                            question +
                                if (expanded) tr("，已展開", lang) else tr("，已收起", lang)
                    },
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    question,
                    style = MaterialTheme.typography.titleMedium,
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
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(),
                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut()
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
