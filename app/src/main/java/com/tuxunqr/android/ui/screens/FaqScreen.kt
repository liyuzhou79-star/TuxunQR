@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.Faq
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.ui.components.BackTopBar

/**
 * 常見問題: fully offline Q&A. Each entry is a collapsible card
 * (same interaction as the changelog cards); the data lives in
 * [Faq], this page only renders it.
 */
@Composable
fun FaqScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    /**
     * Classic FAQ page (v1.0.276 and earlier): the Scaffold
     * block moved out of the FaqScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicFaqLayout() {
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

    /**
     * New FAQ page (v1.0.277, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — an intro line
     * plus 16 offline questions — redrawn under
     * MaterialExpressiveTheme with the expressive motion scheme,
     * emphasised question titles and extra-large card shapes, with
     * a staggered entrance (one block for the intro line, one
     * block for the whole list of cards, not one per card, so the
     * entrance never fights a card's own expand/collapse). The
     * colour scheme is the app's own current four-theme palette,
     * passed straight through. This page has no Button /
     * TextButton at all (each card header is a clickable Row), so
     * there is no shapes() call to make. The cards' expand /
     * collapse (AnimatedVisibility inside FaqCard) is content
     * behaviour and is untouched — only the entrance changes.
     */
    @Composable
    fun ExpressiveFaqLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(topBar = { BackTopBar(tr("常見問題", lang), onBack, expressive = true) }) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveFaqEnter(0) {
                        Text(
                            tr("都是離線內容，不用聯網就能看。點問題展開答案。", lang),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ExpressiveFaqEnter(1) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Faq.ENTRIES.forEach { entry ->
                                FaqCard(
                                    question = tr(entry.question, lang),
                                    answer = tr(entry.answer, lang),
                                    stateKey = entry.question,
                                    expressive = true
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveFaqLayout()
    } else {
        ClassicFaqLayout()
    }
}

/**
 * Staggered entrance for one FAQ-page block (v1.0.277):
 * same look as the other M3E pages — fade in plus a short rise,
 * 300ms, 60ms more delay per block, runs once when the FAQ page
 * opens — but collapse-proof. The v1.0.274 theme page drove
 * its entrance through AnimatedVisibility + MutableTransitionState
 * and folded to zero height after a state change on the user's
 * phone (.275 fix); this helper lays the content out at full
 * size always and only animates drawing, so it can never fold.
 * The AnimatedVisibility inside FaqCard is different: it is the
 * question's own expand/collapse, content behaviour, and stays
 * exactly as it was.
 */
@Composable
private fun ExpressiveFaqEnter(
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
private fun FaqCard(
    question: String,
    answer: String,
    stateKey: String,
    expressive: Boolean = false
) {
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
        shape = if (expressive) MaterialTheme.shapes.extraLarge
        else MaterialTheme.shapes.large,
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
