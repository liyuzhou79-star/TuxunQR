package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.ui.components.AppIconImage
import com.tuxunqr.android.ui.components.ThemeCard

/** First-launch step: pick one of the four themes (changeable later in Settings). */
@Composable
fun ThemePickScreen(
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
