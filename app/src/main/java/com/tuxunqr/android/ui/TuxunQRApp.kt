package com.tuxunqr.android.ui

import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.LanguageLogic

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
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
import com.tuxunqr.android.ui.screens.FeatureGuideScreen
import com.tuxunqr.android.ui.screens.HistoryScreen
import com.tuxunqr.android.ui.screens.HomeScreen
import com.tuxunqr.android.ui.screens.LoginAuthScreen
import com.tuxunqr.android.ui.screens.MoreScreen
import com.tuxunqr.android.ui.screens.PermissionIntroScreen
import com.tuxunqr.android.ui.screens.PermissionsSettingsScreen
import com.tuxunqr.android.ui.screens.QrViewScreen
import com.tuxunqr.android.ui.screens.ResultScreen
import com.tuxunqr.android.ui.screens.ScanScreen
import com.tuxunqr.android.ui.screens.SettingsCreateScreen
import com.tuxunqr.android.ui.screens.SettingsDataScreen
import com.tuxunqr.android.ui.screens.SettingsGeneralScreen
import com.tuxunqr.android.ui.screens.SettingsScanHabitsScreen
import com.tuxunqr.android.ui.screens.SettingsScanScreen
import com.tuxunqr.android.ui.screens.SettingsScreen
import com.tuxunqr.android.ui.screens.ThemePickScreen
import com.tuxunqr.android.ui.screens.ThemesScreen
import com.tuxunqr.android.ui.theme.TuxunQRTheme

@Composable
fun TuxunQRApp() {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context.applicationContext) }
    val historyStore = remember { HistoryStore(context.applicationContext) }
    // The WeChat fallback engine needs an application context
    // once (assets + filesDir for its model files); attaching
    // here is all it takes — without it the engine stays off
    // and the chain is the two-engine chain (v1.0.167).
    remember { com.tuxunqr.android.qr.WeChatQrEngine.attach(context.applicationContext) }

    var theme by remember { mutableStateOf(settings.theme ?: ThemeChoice.PURPLE) }
    // Appearance mode (v1.0.67): SYSTEM keeps the pre-v1.0.67
    // behaviour (dark follows the system); LIGHT / DARK pin the
    // scheme either way. AppearanceLogic makes the one decision.
    var appearanceMode by remember {
        mutableStateOf(
            com.tuxunqr.android.data.AppearanceLogic
                .normalize(settings.appearanceMode)
        )
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val darkTheme = com.tuxunqr.android.data.AppearanceLogic
        .isDark(appearanceMode, systemDark)
    // Interface style (v1.0.266): EXPRESSIVE renders the new
    // Material 3 Expressive home page, CLASSIC the old one.
    // UiStyleLogic normalises anything unexpected to EXPRESSIVE.
    var uiStyle by remember {
        mutableStateOf(
            com.tuxunqr.android.data.UiStyle.normalize(settings.uiStyle)
        )
    }
    // App language (v1.0.203): a manual choice wins, otherwise the
    // system language decides (see LanguageLogic). The effective
    // language is provided down the whole tree, so every screen
    // reads it from LocalAppLanguage and re-composes on change —
    // switching takes effect immediately, no restart.
    var language by remember {
        mutableStateOf(
            com.tuxunqr.android.data.LanguageLogic
                .normalize(settings.language)
        )
    }
    val effectiveLanguage = com.tuxunqr.android.data.LanguageLogic
        .resolve(language, java.util.Locale.getDefault())
    // v1.0.68 audit: edge-to-edge styles the system bars from the
    // SYSTEM ui mode, so a manually pinned appearance left the
    // status / navigation icons the wrong shade for the app's own
    // bars. Follow the EFFECTIVE dark instead, and re-apply
    // whenever the mode or the system state flips it.
    val appView = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        val window = findActivity(appView.context)?.window
            ?: return@SideEffect
        val controller = androidx.core.view
            .WindowInsetsControllerCompat(window, appView)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
    // History loads off the first frame: the home screen renders
    // immediately and the list fills in when the file read lands.
    // Every mutation goes through HistoryStore (which re-reads the
    // file), so a late load can only fill a still-empty state.
    var history by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var templates by remember {
        mutableStateOf(
            com.tuxunqr.android.data.CreateTemplates
                .listFromJson(settings.createTemplatesJson)
        )
    }
    LaunchedEffect(Unit) {
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            historyStore.load()
        }
        if (history.isEmpty()) history = loaded
    }

    // Cold-start landing (v1.0.65): the first-launch steps win
    // over the start-page preference, which only decides between
    // Home and Scan once both steps are done — see
    // StartDestinationLogic.
    val startKey = com.tuxunqr.android.data.StartDestinationLogic.startKey(
        themeChosen = settings.theme != null,
        permissionsIntroDone = settings.permissionsIntroDone,
        storedPreference = settings.startDestination
    )
    val startScreen = when (startKey) {
        com.tuxunqr.android.data.StartDestinationLogic.THEME_PICK ->
            Screen.ThemePick
        com.tuxunqr.android.data.StartDestinationLogic.PERMISSIONS ->
            Screen.PermissionsIntro
        else -> Screen.Home
    }
    // Scan-first opens as Home + Scan: the scan page is what the
    // user sees, and Back from it returns Home instead of leaving
    // the app.
    var stack by remember {
        mutableStateOf(
            if (startKey ==
                com.tuxunqr.android.data.StartDestinationLogic.SCAN
            ) {
                listOf(Screen.Home, Screen.Scan)
            } else {
                listOf(startScreen)
            }
        )
    }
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

    fun recordScan(decoded: DecodedCode): HistoryEntry {
        val now = System.currentTimeMillis()
        val entry = HistoryEntry(
            id = now,
            kind = HistoryEntry.KIND_SCAN,
            content = decoded.text,
            format = decoded.format,
            timestamp = now
        )
        history = historyStore.add(entry)
        return entry
    }

    fun onScanDecoded(decoded: DecodedCode) {
        val entry = recordScan(decoded)
        navigate(
            Screen.Result(
                classifyContent(decoded.text, decoded.format),
                decoded.format,
                entry.id,
                decoded.metadata,
                freshDecode = true
            )
        )
    }

    fun onBatchFinish(items: List<DecodedCode>) {
        val now = System.currentTimeMillis()
        val entries = items.mapIndexed { index, decoded ->
            HistoryEntry(
                id = now + index,
                kind = HistoryEntry.KIND_SCAN,
                content = decoded.text,
                format = decoded.format,
                timestamp = now + index
            )
        }
        history = historyStore.addAll(entries)
    }

    fun onCreated(text: String, format: String) {
        val entry = HistoryEntry(
            id = System.currentTimeMillis(),
            kind = HistoryEntry.KIND_CREATE,
            content = text,
            format = format,
            timestamp = System.currentTimeMillis()
        )
        history = historyStore.add(entry)
    }

    /** Batch generation: every item enters history with its own id. */
    fun onCreatedBatch(items: List<Pair<String, String>>) {
        val now = System.currentTimeMillis()
        val entries = items.mapIndexed { index, (text, format) ->
            HistoryEntry(
                id = now + index,
                kind = HistoryEntry.KIND_CREATE,
                content = text,
                format = format,
                timestamp = now + index
            )
        }
        history = historyStore.addAll(entries)
    }

    /** Restore a backup file; returns how many entries were added. */
    fun onImportBackup(imported: List<HistoryEntry>): Int {
        val before = history.size
        history = historyStore.importMerged(imported)
        return history.size - before
    }

    // System shares (ACTION_SEND): an image is recognised through
    // the same decode path as a gallery pick; text prefills the
    // create page. Shares stay pending until the first-launch steps
    // are done, exactly like shortcut targets, so nothing is lost.
    var shareError by remember { mutableStateOf(false) }
    // Shared-in multi-code picker (v1.0.146): set when a shared
    // picture holds two or more codes; the shared picker layer
    // renders over whatever screen is current.
    var sharePick by remember {
        mutableStateOf<com.tuxunqr.android.ui.screens.MultiCodePick?>(null)
    }
    val sharedImage = ShareBus.imageUri
    val sharedText = ShareBus.text
    LaunchedEffect(sharedImage, sharedText, stack) {
        if (settings.theme == null || !settings.permissionsIntroDone) {
            return@LaunchedEffect
        }
        val cleaned = com.tuxunqr.android.qr.ShareLogic.cleanText(sharedText)
        when (com.tuxunqr.android.qr.ShareLogic.resolve(sharedImage != null, cleaned)) {
            com.tuxunqr.android.qr.ShareLogic.Kind.NONE -> Unit
            com.tuxunqr.android.qr.ShareLogic.Kind.TEXT -> {
                ShareBus.imageUri = null
                ShareBus.text = null
                navigate(Screen.Create(prefill = cleaned))
            }
            com.tuxunqr.android.qr.ShareLogic.Kind.IMAGE -> {
                val uriString = sharedImage ?: return@LaunchedEffect
                ShareBus.imageUri = null
                ShareBus.text = null
                // Null outcome = the picture itself could not be
                // read; otherwise the pair carries the multi-code
                // pass and the single-code chain, routed by
                // MultiPickLogic (v1.0.146: a shared picture with
                // two or more codes gets the same picker as
                // gallery import; cancelling it records nothing
                // and is not the failure dialog's business).
                val outcome = kotlinx.coroutines.withContext(
                    kotlinx.coroutines.Dispatchers.IO
                ) {
                    try {
                        val source = android.graphics.ImageDecoder.createSource(
                            context.contentResolver, android.net.Uri.parse(uriString)
                        )
                        val bitmap = android.graphics.ImageDecoder
                            .decodeBitmap(source) { decoder, info, _ ->
                                val (tw, th) =
                                    com.tuxunqr.android.qr.GalleryImportLogic
                                        .sourceDecodeSize(
                                            info.size.width, info.size.height
                                        )
                                decoder.setTargetSize(tw, th)
                                decoder.allocator =
                                    android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                                decoder.isMutableRequired = false
                            }
                        val multi = com.tuxunqr.android.qr.QrAndroid
                            .decodeBitmapMulti(bitmap)
                        val single =
                            if ((multi?.codes?.size ?: 0) >= 2) null
                            else com.tuxunqr.android.qr.QrAndroid
                                .decodeBitmap(bitmap)
                        multi to single
                    } catch (e: Exception) {
                        null
                    }
                }
                when {
                    outcome == null -> shareError = true
                    com.tuxunqr.android.qr.MultiPickLogic.route(
                        outcome.first?.codes?.size ?: 0,
                        outcome.second != null
                    ) == com.tuxunqr.android.qr.MultiPickLogic.Route.PICK -> {
                        val multi = outcome.first!!
                        sharePick = com.tuxunqr.android.ui.screens
                            .MultiCodePick(multi.bitmap, multi.codes)
                    }
                    outcome.second != null -> onScanDecoded(outcome.second!!)
                    else -> shareError = true
                }
            }
        }
    }

    // Launcher shortcuts: jump straight to scan / create once the
    // first-launch steps are done; the target stays pending until then.
    val shortcutTarget = NavTargetBus.target
    LaunchedEffect(shortcutTarget, stack) {
        val target = shortcutTarget ?: return@LaunchedEffect
        if (settings.theme != null && settings.permissionsIntroDone) {
            when (target) {
                "scan" -> if (current != Screen.Scan) navigate(Screen.Scan)
                "create" -> if (current !is Screen.Create) navigate(Screen.Create())
            }
            NavTargetBus.target = null
        }
    }

    BackHandler(enabled = stack.size > 1) { back() }

    TuxunQRTheme(choice = theme, darkTheme = darkTheme) {
        CompositionLocalProvider(LocalAppLanguage provides effectiveLanguage) {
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
                val renderScreen: @Composable () -> Unit = {
                when (screen) {
                    Screen.ThemePick -> ThemePickScreen(
                        uiStyle = uiStyle,
                        current = theme,
                        onPick = { theme = it },
                        onDone = {
                            settings.theme = theme
                            forward = true
                            stack = if (settings.permissionsIntroDone) {
                                listOf(Screen.Home)
                            } else {
                                listOf(Screen.PermissionsIntro)
                            }
                        }
                    )
                    Screen.PermissionsIntro -> PermissionIntroScreen(
                        uiStyle = uiStyle,
                        settings = settings,
                        onDone = {
                            forward = true
                            stack = listOf(Screen.Home)
                        }
                    )
                    Screen.Home -> {
                        // Local start of today, same Calendar
                        // arithmetic the history page uses; the
                        // counts themselves are aggregated by
                        // TodayCardLogic over the live history.
                        val todayStart = remember {
                            java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        }
                        val todayCard = remember(history, todayStart) {
                            com.tuxunqr.android.data.TodayCardLogic
                                .aggregate(history, todayStart)
                        }
                        HomeScreen(
                            uiStyle = uiStyle,
                            onScan = { navigate(Screen.Scan) },
                            onCreate = { navigate(Screen.Create()) },
                            onCreateFromClipboard = { navigate(Screen.Create(prefill = it)) },
                            onClipboardImageDecoded = { onScanDecoded(it) },
                            onMore = { navigate(Screen.More) },
                            todayCard = todayCard,
                            onTodayCard = {
                                // Same one-shot pattern as the
                                // favourites shortcut: arm, then go.
                                HistoryNavBus.todayRequest.request()
                                navigate(Screen.History)
                            }
                        )
                    }
                    Screen.Scan -> ScanScreen(
                        uiStyle = uiStyle,
                        initialMemory = com.tuxunqr.android.qr.ScanMemoryLogic
                            .entryState(
                                mapOf(
                                    com.tuxunqr.android.qr.ScanMemoryLogic
                                        .KEY_CONTINUOUS to settings.scanContinuous,
                                    com.tuxunqr.android.qr.ScanMemoryLogic
                                        .KEY_FRONT_CAMERA to settings.scanFrontCamera
                                )
                            ),
                        onScanMemoryChange = { continuous, frontCamera ->
                            val write = com.tuxunqr.android.qr.ScanMemoryLogic
                                .persist(continuous, frontCamera)
                            settings.scanContinuous = write.getValue(
                                com.tuxunqr.android.qr.ScanMemoryLogic.KEY_CONTINUOUS
                            )
                            settings.scanFrontCamera = write.getValue(
                                com.tuxunqr.android.qr.ScanMemoryLogic.KEY_FRONT_CAMERA
                            )
                        },
                        vibrateOnScan = settings.vibrateOnScan,
                        soundOnScan = settings.soundOnScan,
                        invertScan = settings.invertScan,
                        autoCopyOnScan = settings.autoCopyOnScan,
                        autoOpenUrlOnScan = settings.autoOpenUrlOnScan,
                        continuousAutoSave = settings.continuousAutoSave,
                        continuousDedupeOnce = settings.continuousDedupeOnce,
                        viewfinderSizeDp = com.tuxunqr.android.qr.ViewfinderLogic
                            .dpFor(settings.viewfinderSize),
                        autoTorchOnLowLight = settings.autoTorchOnLowLight,
                        keepScreenOnScan = settings.keepScreenOnScan,
                        powerSaveScan = settings.powerSaveScan,
                        onBack = { back() },
                        onSingleResult = { onScanDecoded(it) },
                        onOpenResult = { decoded ->
                            // Already recorded by the import flow;
                            // just show it, never record twice. The
                            // note section attaches to the newest
                            // matching scan entry — the one the
                            // import just recorded; no match (batch
                            // not auto-saved) means no note section.
                            val entryId = history
                                .filter {
                                    it.kind == HistoryEntry.KIND_SCAN &&
                                        it.content == decoded.text &&
                                        it.format == decoded.format
                                }
                                .maxByOrNull { it.timestamp }?.id
                            navigate(
                                Screen.Result(
                                    classifyContent(decoded.text, decoded.format),
                                    decoded.format,
                                    entryId,
                                    decoded.metadata,
                                    freshDecode = true
                                )
                            )
                        },
                        onRecord = { recordScan(it) },
                        onBatchFinish = { onBatchFinish(it) },
                        onOpenHistory = { navigate(Screen.History) },
                        latestEntry = history.firstOrNull(),
                        onOpenLatest = { entry ->
                            // Same split as the history page: scans
                            // open their result, creations open the
                            // code view. Nothing is recorded again.
                            if (entry.kind == HistoryEntry.KIND_CREATE) {
                                navigate(
                                    Screen.QrView(entry.content, entry.format, entry.id)
                                )
                            } else {
                                navigate(
                                    Screen.Result(
                                        classifyContent(entry.content, entry.format),
                                        entry.format,
                                        entry.id
                                    )
                                )
                            }
                        }
                    )
                    is Screen.Result -> {
                        // TuxunChat friend codes jump straight
                        // into TuxunChat on a fresh decode
                        // (v1.0.171, the user's ruling: no result
                        // page, no intermediate screen). History
                        // reopens never jump (freshDecode gate,
                        // same as the payment auto-open). When
                        // nothing handles the scheme — TuxunChat
                        // not installed — the ordinary result page
                        // shows the text as-is.
                        val friendJump = screen.freshDecode &&
                            com.tuxunqr.android.qr.FriendCodeLogic
                                .isFriendCode(screen.content.raw)
                        var friendJumpFailed by remember(screen) {
                            mutableStateOf(false)
                        }
                        if (friendJump && !friendJumpFailed) {
                            LaunchedEffect(screen) {
                                val opened = com.tuxunqr.android.util
                                    .Actions.openUrl(
                                        context,
                                        com.tuxunqr.android.qr
                                            .FriendCodeLogic.jumpUri(
                                                screen.content.raw
                                            )
                                    )
                                if (opened) {
                                    back()
                                } else {
                                    friendJumpFailed = true
                                }
                            }
                        }
                        // Login-authorisation codes get their own
                        // explain page (v1.0.121), never the normal
                        // result page — from every entry path, since
                        // they all land on this one dispatch.
                        val loginAuth = screen.content as?
                            com.tuxunqr.android.qr.ScanContent.LoginAuth
                        // The note is read live from the history
                        // state by entry id, so a save shows up
                        // everywhere at once. Both result surfaces
                        // (the explain page included, v1.0.161)
                        // read from this one lookup.
                        val noteEntry = screen.entryId?.let { id ->
                            history.firstOrNull { it.id == id }
                        }
                        if (friendJump && !friendJumpFailed) {
                            // The jump is in flight; show nothing
                            // rather than flashing the result page
                            // for a code that is already leaving.
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.fillMaxSize()
                            ) {}
                        } else if (loginAuth != null) {
                            LoginAuthScreen(
                                uiStyle = uiStyle,
                                content = loginAuth,
                                onBack = { back() },
                                onScanAgain = { navigate(Screen.Scan) },
                                note = noteEntry?.note,
                                onNoteChange = { saved ->
                                    noteEntry?.let {
                                        history = historyStore.setNote(it.id, saved)
                                    }
                                },
                                pinned = noteEntry?.pinned,
                                onPinnedChange = { now ->
                                    noteEntry?.let {
                                        history = historyStore.setPinned(it.id, now)
                                    }
                                }
                            )
                        } else {
                        ResultScreen(
                            uiStyle = uiStyle,
                            content = screen.content,
                            format = screen.format,
                            metadata = screen.metadata,
                            autoOpenPayment = settings.autoOpenPaymentCode &&
                                screen.freshDecode,
                            onBack = { back() },
                            onScanAgain = { navigate(Screen.Scan) },
                            onEditAsText = { text ->
                                navigate(Screen.Create(prefill = text))
                            },
                            note = noteEntry?.note,
                            onNoteChange = { saved ->
                                noteEntry?.let {
                                    history = historyStore.setNote(it.id, saved)
                                }
                            },
                            pinned = noteEntry?.pinned,
                            onPinnedChange = { now ->
                                noteEntry?.let {
                                    history = historyStore.setPinned(it.id, now)
                                }
                            },
                            barcodeHeightTier =
                                com.tuxunqr.android.data.CreateDraft
                                    .fromJson(settings.createDraftJson)
                                    ?.barcodeHeight
                                    ?: com.tuxunqr.android.qr.ImageSizeLogic
                                        .DEFAULT_HEIGHT_TIER
                        )
                        }
                    }
                    is Screen.Create -> CreateScreen(
                        uiStyle = uiStyle,
                        prefill = screen.prefill,
                        defaultEcLevel = settings.defaultEcLevel,
                        recentTypeKeys = settings.recentCreateTypes,
                        onTypeUsed = { key ->
                            settings.recentCreateTypes =
                                com.tuxunqr.android.qr.RecentCreateTypes
                                    .recordUse(settings.recentCreateTypes, key)
                        },
                        initialDraft = screen.draftOverride
                            ?: com.tuxunqr.android.data.CreateDraft
                                .fromJson(settings.createDraftJson),
                        onDraftChange = { draft ->
                            settings.createDraftJson = draft.toJson()
                        },
                        templates = templates,
                        onSaveTemplate = { draft ->
                            val template = com.tuxunqr.android.data.CreateTemplate(
                                id = System.currentTimeMillis(),
                                name = com.tuxunqr.android.data.CreateTemplates
                                    .defaultName(draft, effectiveLanguage),
                                draft = draft
                            )
                            templates = com.tuxunqr.android.data.CreateTemplates
                                .add(templates, template)
                            settings.createTemplatesJson =
                                com.tuxunqr.android.data.CreateTemplates
                                    .listToJson(templates)
                        },
                        onDeleteTemplate = { id ->
                            templates = com.tuxunqr.android.data.CreateTemplates
                                .remove(templates, id)
                            settings.createTemplatesJson =
                                com.tuxunqr.android.data.CreateTemplates
                                    .listToJson(templates)
                        },
                        onBack = { back() },
                        onCreated = { text, format -> onCreated(text, format) },
                        onCreatedBatch = { items -> onCreatedBatch(items) }
                    )
                    is Screen.QrView -> {
                        val noteEntry = screen.entryId?.let { id ->
                            history.firstOrNull { it.id == id }
                        }
                        QrViewScreen(
                            uiStyle = uiStyle,
                            text = screen.text,
                            format = screen.format,
                            onBack = { back() },
                            note = noteEntry?.note,
                            onNoteChange = { saved ->
                                noteEntry?.let {
                                    history = historyStore.setNote(it.id, saved)
                                }
                            },
                            pinned = noteEntry?.pinned,
                            onPinnedChange = { now ->
                                noteEntry?.let {
                                    history = historyStore.setPinned(it.id, now)
                                }
                            },
                            barcodeHeightTier =
                                com.tuxunqr.android.data.CreateDraft
                                    .fromJson(settings.createDraftJson)
                                    ?.barcodeHeight
                                    ?: com.tuxunqr.android.qr.ImageSizeLogic
                                        .DEFAULT_HEIGHT_TIER
                        )
                    }
                    Screen.More -> MoreScreen(
                        uiStyle = uiStyle,
                        onBack = { back() },
                        onGuide = { navigate(Screen.FeatureGuide) },
                        onHistory = { navigate(Screen.History) },
                        onSettings = { navigate(Screen.Settings) },
                        onAbout = { navigate(Screen.About) },
                        favoritesCount = history.count { it.favorite },
                        onFavorites = {
                            // Arm the one-shot request, then go:
                            // the history page consumes it once
                            // when it first composes.
                            HistoryNavBus.favoritesRequest.request()
                            navigate(Screen.History)
                        }
                    )
                    Screen.FeatureGuide -> FeatureGuideScreen(
                        uiStyle = uiStyle,
                        onBack = { back() },
                        onTarget = { target ->
                            when (target) {
                                com.tuxunqr.android.data.FeatureGuide.TARGET_SCAN ->
                                    navigate(Screen.Scan)
                                com.tuxunqr.android.data.FeatureGuide.TARGET_CREATE ->
                                    navigate(Screen.Create())
                                com.tuxunqr.android.data.FeatureGuide.TARGET_HISTORY ->
                                    navigate(Screen.History)
                                com.tuxunqr.android.data.FeatureGuide.TARGET_SETTINGS ->
                                    navigate(Screen.Settings)
                                com.tuxunqr.android.data.FeatureGuide.TARGET_THEMES ->
                                    navigate(Screen.Themes)
                                com.tuxunqr.android.data.FeatureGuide.TARGET_ABOUT ->
                                    navigate(Screen.About)
                            }
                        }
                    )
                    Screen.History -> {
                        // Consumed exactly once, when this branch
                        // first composes; later entries from other
                        // doors find the flag cleared.
                        val favoritesSeed = remember {
                            HistoryNavBus.favoritesRequest.consume()
                        }
                        val todaySeed = remember {
                            HistoryNavBus.todayRequest.consume()
                        }
                        HistoryScreen(
                        uiStyle = uiStyle,
                        initialFavoritesOnly = favoritesSeed,
                        initialTodayOnly = todaySeed,
                        entries = history,
                        onImportBackup = { imported -> onImportBackup(imported) },
                        backupSettings = settings.snapshot(),
                        templates = templates,
                        onRestoreSettings = { snapshot ->
                            settings.applySnapshot(snapshot)
                            snapshot.theme?.let {
                                theme = ThemeChoice.fromName(it)
                            }
                            appearanceMode =
                                com.tuxunqr.android.data.AppearanceLogic
                                    .normalize(snapshot.appearanceMode)
                            language =
                                com.tuxunqr.android.data.LanguageLogic
                                    .normalize(snapshot.language)
                            uiStyle =
                                com.tuxunqr.android.data.UiStyle
                                    .normalize(snapshot.uiStyle)
                        },
                        onRestoreTemplates = { imported ->
                            val (merged, added) =
                                com.tuxunqr.android.data.FullBackup
                                    .mergeTemplates(templates, imported)
                            templates = merged
                            settings.createTemplatesJson =
                                com.tuxunqr.android.data.CreateTemplates
                                    .listToJson(merged)
                            added
                        },
                        onBack = { back() },
                        onOpenScan = { entry ->
                            navigate(
                                Screen.Result(
                                    classifyContent(entry.content, entry.format),
                                    entry.format,
                                    entry.id
                                )
                            )
                        },
                        onOpenCreate = { entry ->
                            navigate(
                                Screen.QrView(entry.content, entry.format, entry.id)
                            )
                        },
                        onRecreate = { entry ->
                            navigate(
                                Screen.Create(
                                    draftOverride =
                                        com.tuxunqr.android.qr.RecreateLogic
                                            .draftFromPayload(entry.content, entry.format)
                                )
                            )
                        },
                        onDelete = { entry -> history = historyStore.remove(entry.id) },
                        onDeleteMany = { ids -> history = historyStore.removeMany(ids) },
                        onSetFavoriteMany = { ids, fav ->
                            history = historyStore.setFavoriteMany(ids, fav)
                        },
                        onSetPinnedMany = { ids, pin ->
                            history = historyStore.setPinnedMany(ids, pin)
                        },
                        onToggleFavorite = { entry ->
                            history = historyStore.toggleFavorite(entry.id)
                        },
                        onTogglePinned = { entry ->
                            history = historyStore.setPinned(entry.id, !entry.pinned)
                        },
                        onClear = {
                            historyStore.clear()
                            history = emptyList()
                        },
                        onScan = { navigate(Screen.Scan) }
                        )
                    }
                    Screen.Themes -> ThemesScreen(
                        current = theme,
                        onPick = {
                            theme = it
                            settings.theme = it
                        },
                        appearanceMode = appearanceMode,
                        onAppearanceMode = {
                            appearanceMode = it
                            settings.appearanceMode = it
                        },
                        uiStyle = uiStyle,
                        onUiStyle = {
                            uiStyle = it
                            settings.uiStyle = it.name
                        },
                        onBack = { back() }
                    )
                    Screen.Settings -> SettingsScreen(
                        uiStyle = uiStyle,
                        themeLabel = theme.label,
                        onBack = { back() },
                        onScanGroup = { navigate(Screen.SettingsScan) },
                        onCreateGroup = { navigate(Screen.SettingsCreate) },
                        onGeneralGroup = { navigate(Screen.SettingsGeneral) },
                        onThemes = { navigate(Screen.Themes) },
                        onDataGroup = { navigate(Screen.SettingsData) },
                        onPermissions = { navigate(Screen.SettingsPermissions) },
                        onAbout = { navigate(Screen.About) }
                    )
                    Screen.SettingsScan -> SettingsScanScreen(
                        uiStyle = uiStyle,
                        settings = settings,
                        onBack = { back() },
                        onHabits = { navigate(Screen.SettingsScanHabits) }
                    )
                    Screen.SettingsScanHabits -> SettingsScanHabitsScreen(
                        uiStyle = uiStyle,
                        settings = settings,
                        onBack = { back() }
                    )
                    Screen.SettingsCreate -> SettingsCreateScreen(
                        uiStyle = uiStyle,
                        settings = settings,
                        onBack = { back() }
                    )
                    Screen.SettingsGeneral -> SettingsGeneralScreen(
                        uiStyle = uiStyle,
                        settings = settings,
                        language = language,
                        onLanguageChange = {
                            language = it
                            settings.language = it
                        },
                        onBack = { back() }
                    )
                    Screen.SettingsData -> {
                        // Usage summary from the same in-memory
                        // history the rest of the app renders;
                        // day boundaries follow the device
                        // timezone via java.time.
                        val usageSummary = remember(history) {
                            val zone = java.time.ZoneId.systemDefault()
                            com.tuxunqr.android.data.UsageSummaryLogic
                                .summarize(
                                    history,
                                    todayEpochDay = java.time.LocalDate
                                        .now(zone).toEpochDay(),
                                    epochDayOf = { ms ->
                                        java.time.Instant.ofEpochMilli(ms)
                                            .atZone(zone).toLocalDate()
                                            .toEpochDay()
                                    }
                                )
                        }
                        SettingsDataScreen(
                        uiStyle = uiStyle,
                        usageSummary = usageSummary,
                        historyCount = history.size,
                        onBack = { back() },
                        onOpenHistory = { navigate(Screen.History) },
                        onClearHistory = {
                            historyStore.clear()
                            history = emptyList()
                        },
                        storageUsage = {
                            com.tuxunqr.android.data.StorageLogic.Usage(
                                historyCount = historyStore.load().size,
                                historyBytes = historyStore.fileSizeBytes(),
                                templateCount = templates.size,
                                draftBytes = settings.createDraftJson
                                    ?.toByteArray(Charsets.UTF_8)?.size?.toLong()
                                    ?: 0L,
                                shareCacheBytes =
                                    com.tuxunqr.android.util.Actions
                                        .shareCacheSizeBytes(context)
                            )
                        },
                        onClearShareCache = {
                            com.tuxunqr.android.util.Actions
                                .clearShareCache(context)
                        }
                        )
                    }
                    Screen.SettingsPermissions -> PermissionsSettingsScreen(
                        uiStyle = uiStyle,
                        settings = settings,
                        onBack = { back() }
                    )
                    Screen.About -> AboutScreen(
                        uiStyle = uiStyle,
                        onBack = { back() },
                        onFaq = { navigate(Screen.Faq) }
                    )
                    Screen.Faq -> com.tuxunqr.android.ui.screens.FaqScreen(
                        uiStyle = uiStyle,
                        onBack = { back() }
                    )
                }
                }
                // Wide windows: list-type pages render in a centred
                // column of readable width instead of stretching
                // edge to edge. Portrait keeps the original layout.
                val listPage = when (screen) {
                    Screen.History, Screen.FeatureGuide, Screen.More,
                    Screen.About, Screen.Faq, Screen.Themes, Screen.Settings,
                    Screen.SettingsScan, Screen.SettingsScanHabits,
                    Screen.SettingsCreate, Screen.SettingsData,
                    Screen.SettingsPermissions -> true
                    else -> false
                }
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val maxContent = com.tuxunqr.android.qr.LayoutLogic
                        .contentMaxWidthDp(
                            com.tuxunqr.android.qr.LayoutLogic
                                .tierFor(maxWidth.value.toInt())
                        )
                    if (maxContent != null && listPage) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .widthIn(max = maxContent.dp)
                                    .fillMaxHeight()
                            ) { renderScreen() }
                        }
                    } else {
                        renderScreen()
                    }
                }
            }
            if (shareError) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { shareError = false },
                    shape = androidx.compose.material3.MaterialTheme.shapes.extraLarge,
                    title = {
                        androidx.compose.material3.Text(
                            com.tuxunqr.android.data.tr(
                                "沒找到碼", effectiveLanguage
                            ),
                            style = androidx.compose.material3.MaterialTheme.typography.titleLargeEmphasized
                        )
                    },
                    text = {
                        androidx.compose.material3.Text(
                            com.tuxunqr.android.data.tr(
                                "這張分享來的圖片裡沒找到 QR 碼或條碼。",
                                effectiveLanguage
                            ) + com.tuxunqr.android.data.tr(
                                "可以換一張更清楚的圖，或者從相冊導入試試。",
                                effectiveLanguage
                            )
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { shareError = false },
                            shapes = androidx.compose.material3.ButtonDefaults.shapes()
                        ) {
                            androidx.compose.material3.Text(
                                com.tuxunqr.android.data.tr(
                                    "好", effectiveLanguage
                                )
                            )
                        }
                    }
                )
            }
            sharePick?.let { pick ->
                com.tuxunqr.android.ui.screens.MultiCodePickLayer(
                    bitmap = pick.bitmap,
                    codes = pick.codes,
                    onPick = { code ->
                        sharePick = null
                        onScanDecoded(code)
                    },
                    onCancel = { sharePick = null }
                )
            }
            BackHandler(enabled = sharePick != null) { sharePick = null }
        }
        }
    }
}

/** The effective app language for the whole tree (v1.0.203). */
val LocalAppLanguage = compositionLocalOf {
    com.tuxunqr.android.data.LanguageLogic.TRADITIONAL
}

/** The hosting Activity behind a (possibly wrapped) context. */
private fun findActivity(
    context: android.content.Context
): android.app.Activity? {
    var ctx: android.content.Context? = context
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
