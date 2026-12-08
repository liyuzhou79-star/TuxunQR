package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * A code card that opens fullscreen on tap, used everywhere a code
 * bitmap is shown (create result, batch cards, the history viewer,
 * the result page's recreated code). The hint line under the card
 * says it can be tapped; the fullscreen state is local and thrown
 * away on close.
 */
@Composable
fun ZoomableCodeCard(bitmap: Bitmap?, wide: Boolean = false) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var fullscreen by remember { mutableStateOf(false) }
    Column {
        Box(
            modifier = if (bitmap != null) {
                Modifier.clickable {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    fullscreen = true
                }.semantics(mergeDescendants = true) {
                    // Accessibility (v1.0.183): the tappable box
                    // itself carried no label — a screen reader
                    // met an unnamed clickable next to the image.
                    // The merged stop names the image and the
                    // action, mirroring the visible hint line
                    // under the card.
                    contentDescription =
                        if (wide) tr("生成的條碼，點按放大查看", lang)
                        else tr("生成的 QR 碼，點按放大查看", lang)
                }
            } else {
                Modifier
            }
        ) {
            CodeBitmapCard(bitmap = bitmap, wide = wide)
        }
        if (bitmap != null) {
            Text(
                tr("點圖可放大查看", lang),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }
    }
    if (fullscreen && bitmap != null) {
        CodeFullscreenDialog(bitmap = bitmap, onDismiss = { fullscreen = false })
    }
}

/** Fullscreen code viewer: pinch to zoom, drag to pan, double-tap resets. */
@Composable
fun CodeFullscreenDialog(bitmap: Bitmap, onDismiss: () -> Unit) {
    val lang = LocalAppLanguage.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = tr("放大查看碼圖", lang),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 6f)
                            offset = if (scale > 1f) offset + pan else Offset.Zero
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        )
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
            // Scrim disc behind the close button (v1.0.322):
            // the white icon sits over the image's white top-right
            // corner (image padding 24dp, button 48dp from 12dp),
            // so a bare icon is nearly invisible. The black disc
            // shows on the white code and hides on the black
            // background, leaving only the white icon — readable
            // on both. Same scrim language as the pick layer's
            // hint chip and the .321 scan page's floating controls.
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = tr("關閉", lang),
                    tint = Color.White
                )
            }
            // Scrim chip under the hint (v1.0.322): bare white
            // text overlapped the image's white bottom margin
            // (image bottom edge 24dp up, text top ~8dp into it)
            // and went unreadable. Same chip as the pick layer's
            // hint — Black 0.55 + shapes.small, 10dp / 4dp inner
            // padding, labelMedium; no fillMaxWidth, so the chip
            // wraps the text instead of stretching full width.
            Text(
                tr("雙指捏合縮放，拖動查看，雙擊恢復", lang),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .background(
                        Color.Black.copy(alpha = 0.55f),
                        MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
