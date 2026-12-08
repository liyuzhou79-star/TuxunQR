@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.ThemeCard

/** First-launch step: pick one of the four themes (changeable later in Settings). */
@Composable
fun ThemePickScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    current: ThemeChoice,
    onPick: (ThemeChoice) -> Unit,
    onDone: () -> Unit
) {
    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveThemePickLayout(
            current = current,
            onPick = onPick,
            onDone = onDone
        )
    } else {
        ClassicThemePickLayout(
            current = current,
            onPick = onPick,
            onDone = onDone
        )
    }
}

/**
 * Staggered entrance for one theme-pick block (v1.0.281):
 * same look as the other M3E pages — fade in plus a short rise,
 * 300ms, 60ms more delay per block, runs once when the theme
 * picker opens — but collapse-proof. The v1.0.274 theme page
 * drove its entrance through AnimatedVisibility +
 * MutableTransitionState and folded to zero height after a state
 * change on the user's phone (.275 fix); this helper lays the
 * content out at full size always and only animates drawing, so
 * it can never fold. Block 0 wraps its icon, title and
 * description in a Column first (a Box stacks multiple children
 * on top of each other); blocks 1 and 2 have their Row as the
 * only child and block 3 is single-child, so they need no wrap.
 */
@Composable
private fun ExpressiveThemePickEnter(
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
 * Classic theme-pick page (v1.0.280 and earlier): the Column
 * block moved out of the ThemePickScreen body verbatim. Nothing
 * in it changed.
 */
@Composable
private fun ClassicThemePickLayout(
    current: ThemeChoice,
    onPick: (ThemeChoice) -> Unit,
    onDone: () -> Unit
) {
    val lang = LocalAppLanguage.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        AppIconImage(88.dp)
        Spacer(Modifier.height(16.dp))
        Text(tr("歡迎使用 TuxunQR", lang), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            tr("先選一個你喜歡的主題色，之後在設置裡隨時能換。", lang),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        val choices = ThemeChoice.entries
        for (rowStart in choices.indices step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ThemeCard(
                    choice = choices[rowStart],
                    selected = current == choices[rowStart],
                    onClick = { onPick(choices[rowStart]) },
                    modifier = Modifier.weight(1f)
                )
                if (rowStart + 1 < choices.size) {
                    ThemeCard(
                        choice = choices[rowStart + 1],
                        selected = current == choices[rowStart + 1],
                        onClick = { onPick(choices[rowStart + 1]) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.height(12.dp))
        val context = androidx.compose.ui.platform.LocalContext.current
        Button(
            onClick = {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onDone()
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Text(tr("開始使用", lang), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * New theme-pick page (v1.0.281, Material 3 Expressive 1.5.0):
 * the same order and content the user fixed — the app icon, the
 * welcome title, the description, four theme cards in two rows,
 * and the "Get started" button — redrawn under
 * MaterialExpressiveTheme with the expressive motion scheme, an
 * emphasised welcome title, theme cards on their expressive
 * branch, and the button on ButtonDefaults.shapes(), with a
 * staggered entrance across four blocks. The colour scheme is
 * the app's own current four-theme palette, passed straight
 * through. The cards' selected state and outline, the onPick /
 * onDone callbacks, and all haptics follow the old page exactly.
 * The spacers sit outside the Enter blocks, in the outer Column,
 * so the 24dp outer margin, the 16dp card gaps and the 24dp
 * tail are exactly the old page's.
 */
@Composable
private fun ExpressiveThemePickLayout(
    current: ThemeChoice,
    onPick: (ThemeChoice) -> Unit,
    onDone: () -> Unit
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
            ExpressiveThemePickEnter(0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(24.dp))
                    AppIconImage(88.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(tr("歡迎使用 TuxunQR", lang), style = MaterialTheme.typography.headlineLargeEmphasized)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("先選一個你喜歡的主題色，之後在設置裡隨時能換。", lang),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            val choices = ThemeChoice.entries
            for (rowStart in choices.indices step 2) {
                ExpressiveThemePickEnter(rowStart / 2 + 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemeCard(
                            choice = choices[rowStart],
                            selected = current == choices[rowStart],
                            onClick = { onPick(choices[rowStart]) },
                            modifier = Modifier.weight(1f),
                            expressive = true
                        )
                        if (rowStart + 1 < choices.size) {
                            ThemeCard(
                                choice = choices[rowStart + 1],
                                selected = current == choices[rowStart + 1],
                                onClick = { onPick(choices[rowStart + 1]) },
                                modifier = Modifier.weight(1f),
                                expressive = true
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(12.dp))
            val context = androidx.compose.ui.platform.LocalContext.current
            ExpressiveThemePickEnter(3) {
                Button(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onDone()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(tr("開始使用", lang), style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
