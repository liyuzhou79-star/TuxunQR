package com.tuxunqr.android.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.ui.components.BackTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("全部"),
    FAVORITES("收藏"),
    SCANS("掃描"),
    CREATES("製作")
}

/**
 * History: scans and creations — searchable, filterable (all /
 * favourites / scans / creates), grouped into 今天 / 更早,
 * star-able, deletable with undo, and exportable to CSV/TXT through
 * the system document picker (no storage permission involved).
 */
@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    onImportBackup: (List<HistoryEntry>) -> Int,
    backupSettings: com.tuxunqr.android.data.SettingsSnapshot,
    templates: List<com.tuxunqr.android.data.CreateTemplate>,
    onRestoreSettings: (com.tuxunqr.android.data.SettingsSnapshot) -> Unit,
    onRestoreTemplates: (List<com.tuxunqr.android.data.CreateTemplate>) -> Int,
    onBack: () -> Unit,
    onOpenScan: (HistoryEntry) -> Unit,
    onOpenCreate: (HistoryEntry) -> Unit,
    onRecreate: (HistoryEntry) -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onDeleteMany: (Set<Long>) -> Unit,
    onSetFavoriteMany: (Set<Long>, Boolean) -> Unit,
    onSetPinnedMany: (Set<Long>, Boolean) -> Unit,
    onToggleFavorite: (HistoryEntry) -> Unit,
    onTogglePinned: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
    onScan: () -> Unit,
    initialFavoritesOnly: Boolean = false,
    initialTodayOnly: Boolean = false
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    // One-shot seed from the More page's favourites shortcut:
    // captured once when this page first composes, never stored.
    var filter by remember {
        mutableStateOf(
            if (initialFavoritesOnly) HistoryFilter.FAVORITES
            else HistoryFilter.ALL
        )
    }
    var formatFilter by remember { mutableStateOf<String?>(null) }
    // Same one-shot seed pattern as the favourites filter above:
    // the home page's today card can ask for the today range once;
    // it is only the initial value, the chips still change it.
    var timeRange by remember {
        mutableStateOf(
            if (initialTodayOnly) {
                com.tuxunqr.android.data.HistoryLogic.TimeRange.TODAY
            } else {
                com.tuxunqr.android.data.HistoryLogic.TimeRange.ALL
            }
        )
    }
    var sortOrder by remember {
        mutableStateOf(com.tuxunqr.android.data.HistoryLogic.SortOrder.NEWEST)
    }
    var selectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmClear by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }
    var exportChoice by remember { mutableStateOf(false) }
    var exportScope by remember {
        mutableStateOf(HistoryExport.ExportScope.ALL)
    }

    // A deletion only commits once the undo snackbar goes away.
    LaunchedEffect(pendingDelete) {
        val entry = pendingDelete ?: return@LaunchedEffect
        val result = snackbar.showSnackbar("已刪除一條記錄", actionLabel = "撤銷")
        if (result != SnackbarResult.ActionPerformed) {
            onDelete(entry)
        }
        if (pendingDelete == entry) pendingDelete = null
    }

    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    // The aggregates below scan the full history (up to the
    // 500-entry cap) and used to be recomputed on EVERY
    // recomposition — any state tick on this page (selection,
    // dialogs, snackbar) re-ran them all (v1.0.117 audit: the
    // filter alone measures ~2 ms per pass over 500 entries on
    // the local bench). They are pure functions of their inputs,
    // so each is remembered on exactly those inputs.
    val stats = remember(entries, todayStart) {
        com.tuxunqr.android.data.HistoryLogic.stats(entries, todayStart)
    }
    // Seven local midnights, oldest first, today last — Calendar
    // arithmetic so month ends and DST stay true natural days.
    val dayStarts = remember {
        (com.tuxunqr.android.data.HistoryChartLogic.DAYS - 1 downTo 0).map { daysAgo ->
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }.timeInMillis
        }
    }
    val weekSeries = remember(entries, dayStarts) {
        com.tuxunqr.android.data.HistoryChartLogic.dailySeries(entries, dayStarts)
    }
    // Format distribution over the full history — the stats
    // card's scope, same as stats and the 7-day chart; the
    // filters below never narrow it (v1.0.79).
    val formatDist = remember(entries) {
        com.tuxunqr.android.data.HistoryLogic.formatDistribution(entries)
    }
    val formatOptions = remember(entries) {
        com.tuxunqr.android.data.HistoryLogic.distinctFormats(entries)
    }
    // A format filter whose format no longer exists falls back to all.
    val effectiveFormat = formatFilter?.takeIf { it in formatOptions }
    val mode = when (filter) {
        HistoryFilter.ALL -> com.tuxunqr.android.data.HistoryLogic.Mode.ALL
        HistoryFilter.FAVORITES -> com.tuxunqr.android.data.HistoryLogic.Mode.FAVORITES
        HistoryFilter.SCANS -> com.tuxunqr.android.data.HistoryLogic.Mode.SCANS
        HistoryFilter.CREATES -> com.tuxunqr.android.data.HistoryLogic.Mode.CREATES
    }
    // nowMs is deliberately NOT a remember key: the rolling
    // 7-day window drifting by the milliseconds between
    // recompositions is invisible, and todayStart (a key) keeps
    // the day boundary exact.
    val pendingDeleteId = pendingDelete?.id
    val visible = remember(
        entries, mode, effectiveFormat, query, timeRange, sortOrder,
        pendingDeleteId, todayStart
    ) {
        com.tuxunqr.android.data.HistoryLogic.filter(
            entries.filter { it.id != pendingDeleteId },
            mode,
            effectiveFormat,
            query,
            timeRange,
            nowMs = System.currentTimeMillis(),
            todayStartMs = todayStart,
            sort = sortOrder
        )
    }

    // Leaving multi-select whenever the history empties out.
    LaunchedEffect(entries.isEmpty()) {
        if (entries.isEmpty() && selectMode) {
            selectMode = false
            selectedIds = emptySet()
        }
    }
    // Pinned entries form their own group at the very top
    // (v1.0.81); the today/earlier groups below only hold the
    // unpinned rest, in every sort order.
    val (pinnedEntries, todayEntries, earlierEntries) =
        remember(visible, todayStart) {
            Triple(
                visible.filter { it.pinned },
                visible.filter { !it.pinned && it.timestamp >= todayStart },
                visible.filter { !it.pinned && it.timestamp < todayStart }
            )
        }

    // Backup: one JSON document through CreateDocument (no permission).
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val text = com.tuxunqr.android.data.FullBackup.toBackupJson(
                        entries, backupSettings, templates,
                        System.currentTimeMillis()
                    )
                    // A null stream means nothing was written; it
                    // must not be reported as a successful backup.
                    val stream = context.contentResolver.openOutputStream(uri, "w")
                    if (stream == null) {
                        false
                    } else {
                        stream.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }
                } catch (e: Exception) {
                    false
                }
            }
            snackbar.showSnackbar(if (ok) "備份好了：${entries.size} 條記錄，設置和模板也一起存了" else "備份失敗，請再試一次")
        }
    }

    // Restore: pick a backup file, parse it, merge it in.
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val message = withContext(Dispatchers.IO) {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        if (bytes.size > com.tuxunqr.android.data.HistoryBackup.MAX_FILE_CHARS) {
                            null
                        } else {
                            String(bytes, Charsets.UTF_8)
                        }
                    }
                    if (text == null) {
                        "這個文件太大了，不像一份備份"
                    } else {
                        when (
                            val parsed =
                                com.tuxunqr.android.data.FullBackup.parseBackup(text)
                        ) {
                            is com.tuxunqr.android.data.FullBackup.ParseResult.Error ->
                                parsed.message
                            is com.tuxunqr.android.data.FullBackup.ParseResult.Ok -> {
                                val added = withContext(Dispatchers.Main) {
                                    val count = onImportBackup(parsed.entries)
                                    parsed.settings?.let { onRestoreSettings(it) }
                                    val templatesAdded = parsed.templates?.let {
                                        onRestoreTemplates(it)
                                    } ?: 0
                                    Triple(count, parsed.settings != null, templatesAdded)
                                }
                                val (addedCount, settingsRestored, templatesAdded) = added
                                buildString {
                                    append("恢復完成：新增 $addedCount 條")
                                    val skipped = parsed.skipped +
                                        (parsed.entries.size - addedCount)
                                    if (skipped > 0) append("，跳過 $skipped 條（重複或損壞）")
                                    if (settingsRestored) append("，設置已恢復")
                                    if (templatesAdded > 0) {
                                        append("，模板新增 $templatesAdded 個")
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    "讀不了這個文件，請換一份備份試試"
                }
            }
            snackbar.showSnackbar(message)
        }
    }

    var pendingExportExt by remember { mutableStateOf<String?>(null) }
    // The rows to export are snapshotted when the user taps a
    // format button, so the document picker coming back later
    // still writes exactly the slice the dialog promised.
    var pendingExportRows by remember {
        mutableStateOf<List<HistoryExport.ExportRow>?>(null)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val ext = pendingExportExt
        val rows = pendingExportRows
        pendingExportExt = null
        pendingExportRows = null
        if (uri == null || ext == null || rows == null) {
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val text = HistoryExport.textFor(ext, rows)
                    // A null stream means nothing was written; it
                    // must not be reported as a successful export.
                    val stream = context.contentResolver.openOutputStream(uri, "w")
                    if (stream == null) {
                        false
                    } else {
                        stream.use { out ->
                            out.write(text.toByteArray(Charsets.UTF_8))
                        }
                        true
                    }
                } catch (e: Exception) {
                    false
                }
            }
            snackbar.showSnackbar(if (ok) "已導出 ${rows.size} 條記錄" else "導出失敗，請再試一次")
        }
    }

    Scaffold(
        topBar = { BackTopBar("歷史記錄", onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (selectMode) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            "已選 ${selectedIds.size} 條",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = {
                                    val count = selectedIds.size
                                    onDeleteMany(selectedIds)
                                    selectedIds = emptySet()
                                    selectMode = false
                                    scope.launch {
                                        snackbar.showSnackbar("已刪除 $count 條記錄")
                                    }
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) {
                                Text(
                                    "批量刪除",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            TextButton(
                                onClick = {
                                    // Opens the export dialog with
                                    // the SELECTED scope preselected;
                                    // exporting is read-only, so the
                                    // selection survives it (v1.0.96).
                                    exportScope = HistoryExport.ExportScope.SELECTED
                                    exportChoice = true
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("導出所選") }
                            TextButton(onClick = {
                                selectMode = false
                                selectedIds = emptySet()
                            }) { Text("退出多選") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = {
                                    onSetFavoriteMany(selectedIds, true)
                                    selectedIds = emptySet()
                                    selectMode = false
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("批量收藏") }
                            TextButton(
                                onClick = {
                                    onSetFavoriteMany(selectedIds, false)
                                    selectedIds = emptySet()
                                    selectMode = false
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("取消收藏") }
                            TextButton(
                                onClick = {
                                    onSetPinnedMany(selectedIds, true)
                                    selectedIds = emptySet()
                                    selectMode = false
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("批量置頂") }
                            TextButton(
                                onClick = {
                                    onSetPinnedMany(selectedIds, false)
                                    selectedIds = emptySet()
                                    selectMode = false
                                },
                                enabled = selectedIds.isNotEmpty()
                            ) { Text("取消置頂") }
                        }
                    }
                }
            }
        }
    ) { padding ->
        // One single scrollable container for the whole page
        // (v1.0.179): the stats card, search field, filter rows and
        // action rows are leading items of the same LazyColumn that
        // carries the entries. They used to be a fixed Column header
        // above the list — with the per-format distribution unbounded
        // (one row per format present) the header alone could exceed
        // the screen and squeeze the entries into a sliver, or off
        // the screen entirely at small heights. Blocks below keep
        // their original indentation inside their item wrappers.
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (entries.isNotEmpty()) {
              item(key = "history-stats") {
                Card(
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatCell("總數", stats.total)
                        StatCell("收藏", stats.favorites)
                        StatCell("今日", stats.today)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    WeeklyChart(weekSeries)
                    if (formatDist.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        FormatDistribution(formatDist)
                    }
                }
              }
            }
            item(key = "history-search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索記錄") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
            }
            item(key = "history-type-chips") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HistoryFilter.entries) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            filter = item
                        },
                        label = { Text(item.label) }
                    )
                }
            }
            }
            if (formatOptions.isNotEmpty()) {
              item(key = "history-format-chips") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = effectiveFormat == null,
                            onClick = {
                                com.tuxunqr.android.util.Feedback
                                    .lightTap(context)
                                formatFilter = null
                            },
                            label = { Text("全部格式") }
                        )
                    }
                    items(formatOptions) { format ->
                        FilterChip(
                            selected = effectiveFormat == format,
                            onClick = {
                                com.tuxunqr.android.util.Feedback
                                    .lightTap(context)
                                formatFilter = format
                            },
                            label = {
                                Text(
                                    com.tuxunqr.android.qr.FormatNames
                                        .displayName(format)
                                )
                            }
                        )
                    }
                }
              }
            }
            item(key = "history-time-chips") {
            LazyRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(com.tuxunqr.android.data.HistoryLogic.TimeRange.entries) { range ->
                    FilterChip(
                        selected = timeRange == range,
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            timeRange = range
                        },
                        label = {
                            Text(
                                when (range) {
                                    com.tuxunqr.android.data.HistoryLogic.TimeRange.ALL ->
                                        "全部時間"
                                    com.tuxunqr.android.data.HistoryLogic.TimeRange.TODAY ->
                                        "今天"
                                    com.tuxunqr.android.data.HistoryLogic.TimeRange.LAST_7_DAYS ->
                                        "近 7 天"
                                }
                            )
                        }
                    )
                }
            }
            }
            item(key = "history-sort-chips") {
            LazyRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(com.tuxunqr.android.data.HistoryLogic.SortOrder.entries) { order ->
                    FilterChip(
                        selected = sortOrder == order,
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            sortOrder = order
                        },
                        label = {
                            Text(
                                when (order) {
                                    com.tuxunqr.android.data.HistoryLogic.SortOrder.NEWEST ->
                                        "最新優先"
                                    com.tuxunqr.android.data.HistoryLogic.SortOrder.OLDEST ->
                                        "最早優先"
                                    com.tuxunqr.android.data.HistoryLogic.SortOrder.FAVORITES_FIRST ->
                                        "收藏優先"
                                }
                            )
                        }
                    )
                }
            }
            }
            item(key = "history-backup-row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        backupLauncher.launch(
                            com.tuxunqr.android.util.FileNames.backupFileName(
                                System.currentTimeMillis()
                            )
                        )
                    },
                    enabled = entries.isNotEmpty()
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null)
                    Text("備份")
                }
                TextButton(onClick = {
                    restoreLauncher.launch(
                        arrayOf("application/json", "text/plain", "*/*")
                    )
                }) {
                    Icon(Icons.Filled.Restore, contentDescription = null)
                    Text("恢復")
                }
            }
            }
            if (entries.isNotEmpty()) {
              item(key = "history-ops-row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {
                        // A SELECTED scope left over from a finished
                        // multi-select session must not strand this
                        // dialog on an empty, disabled scope.
                        if (exportScope == HistoryExport.ExportScope.SELECTED &&
                            selectedIds.isEmpty()
                        ) {
                            exportScope = HistoryExport.ExportScope.ALL
                        }
                        exportChoice = true
                    }) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null)
                        Text("導出")
                    }
                    TextButton(onClick = { confirmClear = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                        Text("清空全部")
                    }
                    if (!selectMode) {
                        TextButton(onClick = { selectMode = true }) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Text("多選")
                        }
                    }
                }
              }
            }
            if (visible.isEmpty()) {
              item(key = "history-empty") {
                Box(Modifier.fillParentMaxHeight(0.75f)) {
                EmptyHistory(
                    modifier = Modifier.fillMaxSize(),
                    onScan = onScan,
                    kind = com.tuxunqr.android.data.HistoryLogic.emptyKind(
                        entries.size, visible.size
                    ),
                    onClearFilters = {
                        query = ""
                        filter = HistoryFilter.ALL
                        formatFilter = null
                        timeRange = com.tuxunqr.android.data.HistoryLogic.TimeRange.ALL
                    }
                )
                }
              }
            } else {
                    // Group headers only make sense in newest-first
                    // order; other sorts render one flat list.
                    if (sortOrder ==
                        com.tuxunqr.android.data.HistoryLogic.SortOrder.NEWEST
                    ) {
                    if (pinnedEntries.isNotEmpty()) {
                        item(key = "group-pinned") {
                            GroupHeader("置頂", pinnedEntries.size)
                        }
                        items(pinnedEntries, key = { it.id }) { entry ->
                            HistoryRow(
                                entry = entry,
                                modifier = Modifier.animateItem(),
                                selectionMode = selectMode,
                                selected = entry.id in selectedIds,
                                onClick = {
                                    if (selectMode) {
                                        selectedIds = if (entry.id in selectedIds) {
                                            selectedIds - entry.id
                                        } else {
                                            selectedIds + entry.id
                                        }
                                    } else if (entry.kind == HistoryEntry.KIND_CREATE) {
                                        onOpenCreate(entry)
                                    } else {
                                        onOpenScan(entry)
                                    }
                                },
                                onDelete = {
                                    pendingDelete?.let { onDelete(it) }
                                    pendingDelete = entry
                                },
                                onToggleFavorite = { onToggleFavorite(entry) },
                                onTogglePinned = { onTogglePinned(entry) },
                                onRecreate = { onRecreate(entry) },
                                onCopyContent = {
                                    com.tuxunqr.android.util.Actions
                                        .copyText(
                                        context,
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .textFor(entry),
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .isSensitive(entry)
                                    )
                                    scope.launch {
                                        snackbar.showSnackbar("已複製")
                                    }
                                },
                                onShareContent = {
                                    // Same share text as the result
                                    // page: structured entries share
                                    // readable lines, not the raw
                                    // machine payload.
                                    com.tuxunqr.android.util.Actions
                                        .shareText(
                                            context,
                                            com.tuxunqr.android.qr.ShareTextLogic
                                                .textFor(
                                                    com.tuxunqr.android.qr
                                                        .classifyContent(
                                                            entry.content,
                                                            entry.format
                                                        ),
                                                    entry.format,
                                                    entry.note
                                                )
                                        )
                                }
                            )
                        }
                    }
                    if (todayEntries.isNotEmpty()) {
                        item(key = "group-today") {
                            GroupHeader("今天", todayEntries.size)
                        }
                        items(todayEntries, key = { it.id }) { entry ->
                            HistoryRow(
                                entry = entry,
                                modifier = Modifier.animateItem(),
                                selectionMode = selectMode,
                                selected = entry.id in selectedIds,
                                onClick = {
                                    if (selectMode) {
                                        selectedIds = if (entry.id in selectedIds) {
                                            selectedIds - entry.id
                                        } else {
                                            selectedIds + entry.id
                                        }
                                    } else if (entry.kind == HistoryEntry.KIND_CREATE) {
                                        onOpenCreate(entry)
                                    } else {
                                        onOpenScan(entry)
                                    }
                                },
                                onDelete = {
                                    pendingDelete?.let { onDelete(it) }
                                    pendingDelete = entry
                                },
                                onToggleFavorite = { onToggleFavorite(entry) },
                                onTogglePinned = { onTogglePinned(entry) },
                                onRecreate = { onRecreate(entry) },
                                onCopyContent = {
                                    com.tuxunqr.android.util.Actions
                                        .copyText(
                                        context,
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .textFor(entry),
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .isSensitive(entry)
                                    )
                                    scope.launch {
                                        snackbar.showSnackbar("已複製")
                                    }
                                },
                                onShareContent = {
                                    // Same share text as the result
                                    // page: structured entries share
                                    // readable lines, not the raw
                                    // machine payload.
                                    com.tuxunqr.android.util.Actions
                                        .shareText(
                                            context,
                                            com.tuxunqr.android.qr.ShareTextLogic
                                                .textFor(
                                                    com.tuxunqr.android.qr
                                                        .classifyContent(
                                                            entry.content,
                                                            entry.format
                                                        ),
                                                    entry.format,
                                                    entry.note
                                                )
                                        )
                                }
                            )
                        }
                    }
                    if (earlierEntries.isNotEmpty()) {
                        item(key = "group-earlier") {
                            GroupHeader("更早", earlierEntries.size)
                        }
                        items(earlierEntries, key = { it.id }) { entry ->
                            HistoryRow(
                                entry = entry,
                                modifier = Modifier.animateItem(),
                                selectionMode = selectMode,
                                selected = entry.id in selectedIds,
                                onClick = {
                                    if (selectMode) {
                                        selectedIds = if (entry.id in selectedIds) {
                                            selectedIds - entry.id
                                        } else {
                                            selectedIds + entry.id
                                        }
                                    } else if (entry.kind == HistoryEntry.KIND_CREATE) {
                                        onOpenCreate(entry)
                                    } else {
                                        onOpenScan(entry)
                                    }
                                },
                                onDelete = {
                                    pendingDelete?.let { onDelete(it) }
                                    pendingDelete = entry
                                },
                                onToggleFavorite = { onToggleFavorite(entry) },
                                onTogglePinned = { onTogglePinned(entry) },
                                onRecreate = { onRecreate(entry) },
                                onCopyContent = {
                                    com.tuxunqr.android.util.Actions
                                        .copyText(
                                        context,
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .textFor(entry),
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .isSensitive(entry)
                                    )
                                    scope.launch {
                                        snackbar.showSnackbar("已複製")
                                    }
                                },
                                onShareContent = {
                                    // Same share text as the result
                                    // page: structured entries share
                                    // readable lines, not the raw
                                    // machine payload.
                                    com.tuxunqr.android.util.Actions
                                        .shareText(
                                            context,
                                            com.tuxunqr.android.qr.ShareTextLogic
                                                .textFor(
                                                    com.tuxunqr.android.qr
                                                        .classifyContent(
                                                            entry.content,
                                                            entry.format
                                                        ),
                                                    entry.format,
                                                    entry.note
                                                )
                                        )
                                }
                            )
                        }
                    }
                    } else {
                        items(visible, key = { it.id }) { entry ->
                            HistoryRow(
                                entry = entry,
                                modifier = Modifier.animateItem(),
                                selectionMode = selectMode,
                                selected = entry.id in selectedIds,
                                onClick = {
                                    if (selectMode) {
                                        selectedIds = if (entry.id in selectedIds) {
                                            selectedIds - entry.id
                                        } else {
                                            selectedIds + entry.id
                                        }
                                    } else if (entry.kind == HistoryEntry.KIND_CREATE) {
                                        onOpenCreate(entry)
                                    } else {
                                        onOpenScan(entry)
                                    }
                                },
                                onDelete = {
                                    pendingDelete?.let { onDelete(it) }
                                    pendingDelete = entry
                                },
                                onToggleFavorite = { onToggleFavorite(entry) },
                                onTogglePinned = { onTogglePinned(entry) },
                                onRecreate = { onRecreate(entry) },
                                onCopyContent = {
                                    com.tuxunqr.android.util.Actions
                                        .copyText(
                                        context,
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .textFor(entry),
                                        com.tuxunqr.android.data.HistoryCopyLogic
                                            .isSensitive(entry)
                                    )
                                    scope.launch {
                                        snackbar.showSnackbar("已複製")
                                    }
                                },
                                onShareContent = {
                                    // Same share text as the result
                                    // page: structured entries share
                                    // readable lines, not the raw
                                    // machine payload.
                                    com.tuxunqr.android.util.Actions
                                        .shareText(
                                            context,
                                            com.tuxunqr.android.qr.ShareTextLogic
                                                .textFor(
                                                    com.tuxunqr.android.qr
                                                        .classifyContent(
                                                            entry.content,
                                                            entry.format
                                                        ),
                                                    entry.format,
                                                    entry.note
                                                )
                                        )
                                }
                            )
                        }
                    }
            }
        }
    }

    if (exportChoice) {
        val chosenRows = HistoryExport.rowsForScope(
            entries, visible, exportScope, selectedIds
        )
        // Checked-but-currently-filtered-out ids do not export;
        // the SELECTED row's count and enabled state follow the
        // rows that would actually be written.
        val selectedRowCount = HistoryExport.selectedRows(visible, selectedIds).size
        AlertDialog(
            onDismissRequest = { exportChoice = false },
            title = { Text("導出歷史記錄") },
            text = {
                Column {
                    Text("選一種格式，接著挑保存位置。內容包括類型、內容和時間，有備註時也會帶上備註。")
                    Spacer(Modifier.height(12.dp))
                    ExportScopeRow(
                        label = "全部記錄（${entries.size} 條）",
                        selected = exportScope == HistoryExport.ExportScope.ALL,
                        enabled = true,
                        onClick = { exportScope = HistoryExport.ExportScope.ALL }
                    )
                    ExportScopeRow(
                        label = "目前篩選結果（${visible.size} 條）",
                        selected = exportScope == HistoryExport.ExportScope.FILTERED,
                        enabled = visible.isNotEmpty(),
                        onClick = { exportScope = HistoryExport.ExportScope.FILTERED }
                    )
                    ExportScopeRow(
                        label = "所選記錄（${selectedRowCount} 條）",
                        selected = exportScope == HistoryExport.ExportScope.SELECTED,
                        enabled = selectedRowCount > 0,
                        onClick = { exportScope = HistoryExport.ExportScope.SELECTED }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        exportChoice = false
                        pendingExportRows = chosenRows
                        pendingExportExt = "csv"
                        exportLauncher.launch(HistoryExport.exportFileName(System.currentTimeMillis(), "csv"))
                    },
                    enabled = chosenRows.isNotEmpty()
                ) { Text("CSV") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            exportChoice = false
                            pendingExportRows = chosenRows
                            pendingExportExt = "txt"
                            exportLauncher.launch(HistoryExport.exportFileName(System.currentTimeMillis(), "txt"))
                        },
                        enabled = chosenRows.isNotEmpty()
                    ) { Text("TXT") }
                    TextButton(onClick = { exportChoice = false }) { Text("取消") }
                }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空全部記錄？") },
            text = { Text("掃描和製作的歷史都會刪掉，刪了就找不回來了。") },
            confirmButton = {
                Button(onClick = {
                    confirmClear = false
                    pendingDelete = null
                    onClear()
                }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun GroupHeader(label: String, count: Int) {
    Text(
        "$label · $count 條",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

/** One selectable scope row in the export dialog: radio + label,
 *  the whole row tappable, dimmed as one when disabled. */
@Composable
private fun ExportScopeRow(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onClick()
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onClick()
            },
            enabled = enabled
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun EmptyHistory(
    onScan: () -> Unit,
    kind: com.tuxunqr.android.data.HistoryLogic.EmptyKind,
    onClearFilters: () -> Unit = {},
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val filtered =
        kind == com.tuxunqr.android.data.HistoryLogic.EmptyKind.FILTERED
    Column(
        modifier = modifier
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.QrCodeScanner,
            contentDescription = null,
            modifier = Modifier.height(56.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (filtered) "沒有符合條件的記錄" else "還沒有記錄",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (filtered) "記錄都還在，是被搜索或篩選擋住了。" else "掃過的、做過的都會自動存在這裡。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (filtered) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    onClearFilters()
                },
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text("清除篩選")
            }
        } else {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    onScan()
                },
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text("去掃一個")
            }
        }
    }
}

/** One animated bar of the weekly chart; zero values keep a faint
 *  baseline stub so the day still visibly occupies its slot. */
@Composable
private fun ChartBar(value: Int, max: Int, color: Color) {
    val target = com.tuxunqr.android.data.HistoryChartLogic.barFraction(value, max)
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 300),
        label = "weekBar"
    )
    Box(
        modifier = Modifier
            .width(10.dp)
            .height(2.dp + 54.dp * fraction)
            .background(
                if (value == 0) color.copy(alpha = 0.25f) else color,
                RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
            )
    )
}

/** Last-7-days scan/create bar chart for the stats card. All counts
 *  come from HistoryChartLogic; this only lays out bars and labels. */
@Composable
private fun WeeklyChart(
    series: List<com.tuxunqr.android.data.HistoryChartLogic.DayCounts>
) {
    val max = com.tuxunqr.android.data.HistoryChartLogic.maxValue(series)
    val scanColor = MaterialTheme.colorScheme.primary
    val createColor = MaterialTheme.colorScheme.tertiary
    val weekdayFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = "近七天記錄圖表" }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(scanColor, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(6.dp))
            Text(
                "掃描",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(16.dp))
            Box(Modifier.size(8.dp).background(createColor, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(6.dp))
            Text(
                "製作",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                "近七天",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            series.forEachIndexed { index, day ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${day.total}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.height(56.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        ChartBar(day.scans, max, scanColor)
                        ChartBar(day.creates, max, createColor)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (index == series.lastIndex) "今天"
                        else weekdayFormat.format(Date(day.dayStartMs)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Per-format counts under the weekly chart, inside the same
 *  stats card. All numbers come from HistoryLogic; this only
 *  lays out one labelled horizontal bar per format. */
@Composable
private fun FormatDistribution(
    dist: List<com.tuxunqr.android.data.HistoryLogic.FormatCount>
) {
    val max = dist.maxOfOrNull { it.count } ?: 0
    val barColor = MaterialTheme.colorScheme.primary
    val summary = dist.joinToString("、") { "${it.displayName} ${it.count} 條" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = "格式分布：$summary" },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "格式分布",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        dist.forEach { row ->
            val target =
                com.tuxunqr.android.data.HistoryLogic.distributionFraction(row.count, max)
            val fraction by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(durationMillis = 300),
                label = "formatBar"
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    // No line cap (v1.0.182): this label is the
                    // row's only name for the format — there is
                    // no detail page behind a stats row — and the
                    // longest names (GS1 DataBar 擴展/有限) only
                    // just fit the 92dp column at fontScale 1.0,
                    // so a cap would silently truncate them from
                    // 1.3 up. The name set is closed; the label
                    // wraps inside its column and the row grows.
                    modifier = Modifier.width(92.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                            .height(10.dp)
                            .background(barColor, RoundedCornerShape(5.dp))
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "${row.count}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePinned: () -> Unit = {},
    onRecreate: () -> Unit = {},
    onCopyContent: () -> Unit = {},
    onShareContent: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val timeText = remember(entry.timestamp) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }
    val menuActions = com.tuxunqr.android.data.HistoryMenuLogic
        .actionsFor(entry, selectionMode)
    var menuOpen by remember(entry.id) { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth().combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                onClick = {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    onClick()
                },
                onLongClick = {
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    // Multi-select has no menu: a long press there
                    // just toggles the checkbox, like a tap.
                    if (menuActions.isNotEmpty()) {
                        menuOpen = true
                    } else {
                        onClick()
                    }
                }
            ),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            ListItem(
                headlineContent = {
                    Text(
                        entry.content.replace("\n", " "),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                supportingContent = {
                    Column {
                        val kindLabel = if (entry.kind == HistoryEntry.KIND_CREATE) "製作" else "掃描"
                        // Product barcodes add their GS1 registration
                        // place (v1.0.36); other entries are unchanged.
                        val gs1Suffix = com.tuxunqr.android.qr.Gs1Prefix
                            .historySuffix(entry.format, entry.content)
                        // A failed check digit is worth row space
                        // even here (v1.0.76); a valid one is not.
                        val checkWarning = com.tuxunqr.android.qr.Gs1CheckDigit
                            .historyWarning(entry.format, entry.content)
                        // An unencrypted http URL earns a warning
                        // here too (v1.0.78); https rows are unchanged.
                        val urlWarning = com.tuxunqr.android.qr.UrlParts
                            .historyWarning(entry.format, entry.content)
                        // Payment collection codes say so on the
                        // row too (v1.0.104); other rows unchanged.
                        val paymentSuffix = com.tuxunqr.android.qr
                            .PaymentCodeLogic.historySuffix(entry.content)
                        // Login-authorisation codes say so too
                        // (v1.0.128), same slot and shape; the two
                        // classifiers are mutually exclusive, so a
                        // row never grows both suffixes.
                        val loginSuffix = com.tuxunqr.android.qr
                            .LoginAuthLogic.historySuffix(entry.content)
                        Text(
                            "$kindLabel · " +
                                com.tuxunqr.android.qr.FormatNames.displayName(entry.format) +
                                (gs1Suffix?.let { " · $it" } ?: "") +
                                (checkWarning?.let { " · $it" } ?: "") +
                                (urlWarning?.let { " · $it" } ?: "") +
                                (paymentSuffix?.let { " · $it" } ?: "") +
                                (loginSuffix?.let { " · $it" } ?: "") +
                                " · $timeText"
                        )
                        // The entry's note rides one small line
                        // under the meta row (v1.0.51); note-less
                        // rows render exactly as before.
                        if (com.tuxunqr.android.data.NoteLogic.hasNote(entry.note)) {
                            Text(
                                "備註：" + com.tuxunqr.android.data.NoteLogic
                                    .listLine(entry.note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                leadingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // A pinned entry carries a small pin ahead
                        // of its kind icon (v1.0.81); unpinned rows
                        // render exactly as before.
                        if (entry.pinned) {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "已置頂",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Icon(
                            if (entry.kind == HistoryEntry.KIND_CREATE) Icons.Filled.QrCode2
                            else Icons.Filled.QrCodeScanner,
                            contentDescription = null
                        )
                    }
                },
                trailingContent = {
                    if (selectionMode) {
                        androidx.compose.material3.Checkbox(
                            checked = selected,
                            onCheckedChange = {
                                com.tuxunqr.android.util.Feedback
                                    .lightTap(context)
                                onClick()
                            }
                        )
                    } else Row {
                        if (entry.kind == HistoryEntry.KIND_CREATE) {
                            IconButton(onClick = {
                                com.tuxunqr.android.util.Feedback
                                    .lightTap(context)
                                onRecreate()
                            }) {
                                Icon(
                                    Icons.Filled.Replay,
                                    contentDescription = "再做一個"
                                )
                            }
                        }
                        IconButton(onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            onToggleFavorite()
                        }) {
                            Icon(
                                if (entry.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (entry.favorite) "取消收藏" else "收藏",
                                tint = if (entry.favorite) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            onDelete()
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "刪除")
                        }
                    }
                }
            )
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false }
        ) {
            menuActions.forEach { action ->
                when (action) {
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.OPEN ->
                        DropdownMenuItem(
                            text = { Text("打開") },
                            leadingIcon = {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onClick() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.COPY ->
                        DropdownMenuItem(
                            text = { Text("複製內容") },
                            leadingIcon = {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onCopyContent() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.SHARE ->
                        DropdownMenuItem(
                            text = { Text("分享內容") },
                            leadingIcon = {
                                Icon(Icons.Filled.Share, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onShareContent() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.TOGGLE_FAVORITE ->
                        DropdownMenuItem(
                            text = {
                                Text(if (entry.favorite) "取消收藏" else "收藏")
                            },
                            leadingIcon = {
                                Icon(
                                    if (entry.favorite) Icons.Filled.Star
                                    else Icons.Outlined.StarBorder,
                                    contentDescription = null
                                )
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onToggleFavorite() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.TOGGLE_PIN ->
                        DropdownMenuItem(
                            text = {
                                Text(if (entry.pinned) "取消置頂" else "置頂")
                            },
                            leadingIcon = {
                                Icon(
                                    if (entry.pinned) Icons.Filled.PushPin
                                    else Icons.Outlined.PushPin,
                                    contentDescription = null
                                )
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onTogglePinned() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.RECREATE ->
                        DropdownMenuItem(
                            text = { Text("再做一個") },
                            leadingIcon = {
                                Icon(Icons.Filled.Replay, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onRecreate() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.DELETE ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "刪除",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onDelete() }
                        )
                }
            }
        }
    }
}
