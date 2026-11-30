package com.tuxunqr.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryStore
import com.tuxunqr.android.data.SettingsStore
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.ui.screens.AboutScreen
import com.tuxunqr.android.ui.screens.CreateScreen
import com.tuxunqr.android.ui.screens.HistoryScreen
import com.tuxunqr.android.ui.screens.HomeScreen
import com.tuxunqr.android.ui.screens.MoreScreen
import com.tuxunqr.android.ui.screens.QrViewScreen
import com.tuxunqr.android.ui.screens.ResultScreen
import com.tuxunqr.android.ui.screens.ScanScreen
import com.tuxunqr.android.ui.screens.SettingsScreen
import com.tuxunqr.android.ui.screens.ThemePickScreen
import com.tuxunqr.android.ui.screens.ThemesScreen
import com.tuxunqr.android.ui.theme.TuxunQRTheme

@Composable
fun TuxunQRApp() {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context.applicationContext) }
    val historyStore = remember { HistoryStore(context.applicationContext) }

    var theme by remember { mutableStateOf(settings.theme ?: ThemeChoice.PURPLE) }
    var history by remember { mutableStateOf(historyStore.load()) }

    val startScreen = if (settings.theme == null) Screen.ThemePick else Screen.Home
    var stack by remember { mutableStateOf(listOf(startScreen)) }
    var forward by remember { mutableStateOf(true) }
    val current = stack.last()

    fun navigate(screen: Screen) {
        forward = true
        stack = stack + screen
    }

    fun back() {
        if (stack.size > 1) {
            forward = false
            stack = stack.dropLast(1)
        }
    }

    fun onScanDecoded(decoded: DecodedCode) {
        val entry = HistoryEntry(
            id = System.currentTimeMillis(),
            kind = HistoryEntry.KIND_SCAN,
            content = decoded.text,
            format = decoded.format,
            timestamp = System.currentTimeMillis()
        )
        history = historyStore.add(entry)
        navigate(Screen.Result(classifyContent(decoded.text, decoded.format)))
    }

    fun onCreated(text: String) {
        val entry = HistoryEntry(
            id = System.currentTimeMillis(),
            kind = HistoryEntry.KIND_CREATE,
            content = text,
            format = "QR_CODE",
            timestamp = System.currentTimeMillis()
        )
        history = historyStore.add(entry)
    }

    BackHandler(enabled = stack.size > 1) { back() }

    TuxunQRTheme(choice = theme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    if (forward) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                label = "screen"
            ) { screen ->
                when (screen) {
                    Screen.ThemePick -> ThemePickScreen(
                        current = theme,
                        onPick = { theme = it },
                        onDone = {
                            settings.theme = theme
                            forward = true
                            stack = listOf(Screen.Home)
                        }
                    )
                    Screen.Home -> HomeScreen(
                        onScan = { navigate(Screen.Scan) },
                        onCreate = { navigate(Screen.Create) },
                        onMore = { navigate(Screen.More) }
                    )
                    Screen.Scan -> ScanScreen(
                        vibrateOnScan = settings.vibrateOnScan,
                        soundOnScan = settings.soundOnScan,
                        onBack = { back() },
                        onDecoded = { onScanDecoded(it) },
                        onOpenHistory = { navigate(Screen.History) }
                    )
                    is Screen.Result -> ResultScreen(
                        content = screen.content,
                        onBack = { back() }
                    )
                    Screen.Create -> CreateScreen(
                        onBack = { back() },
                        onCreated = { onCreated(it) }
                    )
                    is Screen.QrView -> QrViewScreen(
                        text = screen.text,
                        onBack = { back() }
                    )
                    Screen.More -> MoreScreen(
                        onBack = { back() },
                        onHistory = { navigate(Screen.History) },
                        onThemes = { navigate(Screen.Themes) },
                        onSettings = { navigate(Screen.Settings) },
                        onAbout = { navigate(Screen.About) }
                    )
                    Screen.History -> HistoryScreen(
                        entries = history,
                        onBack = { back() },
                        onOpenScan = { entry ->
                            navigate(
                                Screen.Result(
                                    classifyContent(entry.content, entry.format)
                                )
                            )
                        },
                        onOpenCreate = { entry -> navigate(Screen.QrView(entry.content)) },
                        onDelete = { entry -> history = historyStore.remove(entry.id) },
                        onClear = {
                            historyStore.clear()
                            history = emptyList()
                        },
                        onScan = { navigate(Screen.Scan) }
                    )
                    Screen.Themes -> ThemesScreen(
                        current = theme,
                        onPick = {
                            theme = it
                            settings.theme = it
                        },
                        onBack = { back() }
                    )
                    Screen.Settings -> SettingsScreen(
                        settings = settings,
                        themeLabel = theme.label,
                        onBack = { back() },
                        onThemes = { navigate(Screen.Themes) },
                        onAbout = { navigate(Screen.About) }
                    )
                    Screen.About -> AboutScreen(onBack = { back() })
                }
            }
        }
    }
}
