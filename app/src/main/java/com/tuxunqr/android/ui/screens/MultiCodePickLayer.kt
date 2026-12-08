package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.qr.DecodedCode
import kotlin.math.roundToInt

/**
 * One still picture holding two or more codes, waiting for the
 * user to pick one (v1.0.143 for gallery import; shared by every
 * single-picture entry since v1.0.146 — gallery, clipboard
 * image, shared-in image). [bitmap] is the bitmap the decode ran
 * on (downscaled exactly like the single path), so marker
 * coordinates and the picture share one space.
 */
data class MultiCodePick(
    val bitmap: Bitmap,
    val codes: List<DecodedCode>
)

/**
 * The multi-code still picker: the picture shown whole
 * (fit-centre — every marker must stay visible, so no crop),
 * one freeze-style marker per code, and no confirm step:
 * tapping a marker opens that code's result at once through
 * the entry's ordinary single-import flow. Tapping anywhere
 * else or the cancel button dismisses the layer with nothing
 * recorded; the caller adds the system-back dismissal
 * (BackHandler), as the scan page does.
 */
@Composable
fun MultiCodePickLayer(
    bitmap: Bitmap,
    codes: List<DecodedCode>,
    onPick: (DecodedCode) -> Unit,
    onCancel: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        val containerW = maxWidth.value
        val containerH = maxHeight.value
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = tr("導入的圖片", lang),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        // A tap anywhere else cancels; the markers are composed
        // later, so they take their taps first.
        Box(
            modifier = Modifier.fillMaxSize().pointerInput(bitmap) {
                detectTapGestures { onCancel() }
            }
        )
        codes.forEachIndexed { index, code ->
            val centre = com.tuxunqr.android.qr.FreezeGeometry.centerOf(
                code.points, bitmap.width, bitmap.height
            )
            val screen = com.tuxunqr.android.qr.FreezeGeometry
                .imageToContainerFit(
                    centre.first, centre.second,
                    bitmap.width, bitmap.height,
                    containerW, containerH
                )
            // The freeze layer's marker (v1.0.102 visual,
            // v1.0.118 touch box and per-code label), minus the
            // selected state: a tap here goes straight to the
            // result, there is nothing to confirm on a still.
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (screen.first.dp.toPx() - 48.dp.toPx() / 2)
                                .roundToInt(),
                            (screen.second.dp.toPx() - 48.dp.toPx() / 2)
                                .roundToInt()
                        )
                    }
                    .size(48.dp)
                    .clickable {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onPick(code)
                    }
                    .semantics {
                        contentDescription =
                            com.tuxunqr.android.qr.FreezeGeometry
                                .markerContentDescription(
                                    index,
                                    codes.size,
                                    com.tuxunqr.android.qr.FormatNames
                                        .displayName(code.format, lang),
                                    false
                                , lang)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            Color(
                                com.tuxunqr.android.qr.ScanOverlayLogic
                                    .SUCCESS_GREEN_ARGB.toInt()
                            ),
                            CircleShape
                        )
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                tr("這張圖裡找到 %s 個碼，點一個標記看它的結果", lang).format(codes.size),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .background(
                        Color.Black.copy(alpha = 0.55f),
                        MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(12.dp))
            // Scrim behind the cancel button (v1.0.322): a
            // bare white TextButton vanishes over a bright photo,
            // while the hint chip directly above it already
            // carries the Black 0.55 scrim. Same chip, same rank.
            TextButton(
                onClick = onCancel,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.background(
                    Color.Black.copy(alpha = 0.55f),
                    MaterialTheme.shapes.small
                )
            ) {
                Text(tr("取消", lang), color = Color.White)
            }
        }
    }
}
