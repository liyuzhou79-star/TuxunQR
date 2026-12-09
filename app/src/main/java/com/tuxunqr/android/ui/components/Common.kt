@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.components

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.R
import com.tuxunqr.android.data.ThemeChoice

/** The app icon as a bitmap (never the adaptive mipmap: that crashes painterResource). */
@Composable
fun AppIconImage(size: Dp, modifier: Modifier = Modifier) {
    val lang = LocalAppLanguage.current
    Image(
        painter = painterResource(R.drawable.app_icon),
        contentDescription = tr("TuxunQR 圖標", lang),
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.large)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(title: String, onBack: () -> Unit, expressive: Boolean = false) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    TopAppBar(
        title = { Text(title, style = if (expressive) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = {
                // One wiring point gives every page's back
                // button its tap feedback (v1.0.103 audit).
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回", lang))
            }
        }
    )
}

/** Primary colour of each theme, for the picker swatches. */
fun themeSwatch(choice: ThemeChoice): Color = when (choice) {
    ThemeChoice.MONO -> Color(0xFF1B1B1B)
    ThemeChoice.PURPLE -> Color(0xFF6C4CE0)
    ThemeChoice.PINK -> Color(0xFFC2185B)
    ThemeChoice.BLUE -> Color(0xFF1565C0)
}

/**
 * The design spec's press feedback for big cards and the primary
 * button: a gentle 0.98 spring scale while pressed, on top of the
 * official ripple. Returns the current scale for a graphicsLayer.
 */
@Composable
fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    return scale
}

/** One selectable theme card: colour preview + name + check when active. */
@Composable
fun ThemeCard(
    choice: ThemeChoice,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val borderColor = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.outlineVariant
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interactionSource)
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        onClick = {
            // The design card asks for a light haptic tap when a
            // theme card is picked; Feedback.lightTap existed for
            // exactly this but was never wired up (found in the
            // v1.0.29 full audit, fixed here at the one shared card).
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = borderColor,
                shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large
            )
            .animateContentSize()
            // Expose the picked state the standard way (the check
            // icon's "已選" label also rides along in the card's
            // merged semantics; this is the belt-and-braces proper
            // property, added by the v1.0.71 accessibility audit).
            .semantics { this.selected = selected },
        shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(themeSwatch(choice))
                    // v1.0.68 audit: the MONO swatch (#1B1B1B) sits
                    // on the dark card at a measured 1.01:1 — an
                    // outline ring from the live scheme keeps every
                    // swatch visible in both modes.
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.outline,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = tr("已選", lang),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    choice.displayName(lang),
                    style = if (expressive) MaterialTheme.typography.titleMediumEmphasized
                    else MaterialTheme.typography.titleMedium
                )
                if (choice == ThemeChoice.PURPLE) {
                    Text(
                        tr("（默認）", lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Position-aware corner shapes for a settings row group (v1.0.317,
 * Beta sample, same language as the home group in .313): the group's
 * outer corners stay extraLarge, the corners where two rows meet go
 * small and flat, so the rows read as one connected group. Every
 * corner size is taken from the shapes tokens — no hand-written dp
 * corner anywhere. The middle rows use shapes.small as-is, a lone
 * row uses shapes.extraLarge as-is.
 */
@Composable
fun settingsGroupTopShape(): Shape = RoundedCornerShape(
    topStart = MaterialTheme.shapes.extraLarge.topStart,
    topEnd = MaterialTheme.shapes.extraLarge.topEnd,
    bottomStart = MaterialTheme.shapes.small.bottomStart,
    bottomEnd = MaterialTheme.shapes.small.bottomEnd
)

@Composable
fun settingsGroupBottomShape(): Shape = RoundedCornerShape(
    topStart = MaterialTheme.shapes.small.topStart,
    topEnd = MaterialTheme.shapes.small.topEnd,
    bottomStart = MaterialTheme.shapes.extraLarge.bottomStart,
    bottomEnd = MaterialTheme.shapes.extraLarge.bottomEnd
)

/**
 * The shared row container for the seven settings groups
 * (v1.0.317): one surfaceContainerLow card around a bare settings
 * row (a SwitchRow, a radio ListItem or a navigation ListItem).
 * A container only — it carries no onClick of its own, so the
 * row's own toggleable / selectable / clickable and its TalkBack
 * semantics stay exactly where they were. The caller passes the
 * position shape (top / small / bottom / extraLarge) so the rows
 * of one group join up with 4dp seams and big outer corners.
 */
@Composable
fun SettingsRowCard(
    shape: Shape,
    content: @Composable () -> Unit
) {
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

/**
 * The history-entry pin row shared by the result page and the
 * code view (v1.0.81): a card in the note card's shape holding a
 * pin icon, the label and a switch. Flipping the switch reports
 * the new value through [onToggle]; the caller owns persistence
 * and the snackbar. Pinned entries lead the history list.
 */
@Composable
fun PinSection(
    pinned: Boolean,
    onToggle: (Boolean) -> Unit,
    bare: Boolean = false,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    // bare (v1.0.102): render the row without its own card, for
    // hosts that group this section into a shared card (the
    // result page's 「這條記錄」 group).
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.PushPin,
                contentDescription = null,
                tint = if (pinned) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tr("置頂這條記錄", lang),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    tr("置頂後一直排在歷史列表最前面", lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.Switch(
                checked = pinned,
                onCheckedChange = { now ->
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    onToggle(now)
                },
                modifier = Modifier.semantics {
                    contentDescription = tr("置頂這條記錄", lang)
                }
            )
        }
    }
    if (bare) {
        row()
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            row()
        }
    }
}

/**
 * The history-entry note section shared by the result page and
 * the code view (v1.0.51): a card showing the current note (or a
 * grey invitation to add one); tapping it opens the editor
 * dialog. Saving reports the [com.tuxunqr.android.data.NoteLogic]
 * normalized value back through [onSave] — blank means cleared.
 * The caller owns persistence and the snackbar.
 */
@Composable
fun NoteSection(
    note: String,
    onSave: (String) -> Unit,
    bare: Boolean = false,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var editing by remember { mutableStateOf(false) }
    // bare (v1.0.102): the same column without its own card; the
    // tap-to-edit moves onto the column itself.
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (bare) {
                        Modifier.clickable {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            editing = true
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(16.dp)
        ) {
            Text(
                tr("備註", lang),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            if (note.isBlank()) {
                Text(
                    tr("加一條備註，寫清這條記錄是幹嘛的", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(note, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    if (bare) {
        body()
    } else {
        Card(
            onClick = {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                editing = true
            },
            modifier = Modifier.fillMaxWidth(),
            shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            body()
        }
    }
    if (editing) {
        var draft by remember { mutableStateOf(note) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editing = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(tr("備註", lang), style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(tr("寫一句這條記錄是幹嘛的", lang)) },
                        minLines = 3,
                        maxLines = 6,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${com.tuxunqr.android.data.NoteLogic.normalize(draft).length}" +
                            " / ${com.tuxunqr.android.data.NoteLogic.MAX_CHARS}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        editing = false
                        onSave(
                            com.tuxunqr.android.data.NoteLogic.normalize(draft)
                        )
                    },
                    shapes = androidx.compose.material3.ButtonDefaults.shapes()
                ) { Text(tr("保存", lang)) }
            },
            dismissButton = {
                Row {
                    if (note.isNotBlank()) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                editing = false
                                onSave("")
                            },
                            shapes = androidx.compose.material3.ButtonDefaults.shapes()
                        ) { Text(tr("清除備註", lang)) }
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { editing = false },
                        shapes = androidx.compose.material3.ButtonDefaults.shapes()
                    ) { Text(tr("取消", lang)) }
                }
            }
        )
    }
}
