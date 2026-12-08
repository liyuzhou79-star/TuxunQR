@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.data.HistoryExport
import com.tuxunqr.android.data.UiStyle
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
    CREATES("製作");

    fun displayName(language: String): String = tr(label, language)
}

/**
 * History: scans and creations — searchable, filterable (all /
 * favourites / scans / creates), grouped into 今天 / 更早,
 * star-able, deletable with undo, and exportable to CSV/TXT through
 * the system document picker (no storage permission involved).
 */
@Composable
fun HistoryScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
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
    val lang = LocalAppLanguage.current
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
        val result = snackbar.showSnackbar(tr("已刪除一條記錄", lang), actionLabel = tr("撤銷", lang))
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
        pendingDeleteId, todayStart, lang
    ) {
        com.tuxunqr.android.data.HistoryLogic.filter(
            entries.filter { it.id != pendingDeleteId },
            mode,
            effectiveFormat,
            query,
            timeRange,
            nowMs = System.currentTimeMillis(),
            todayStartMs = todayStart,
            sort = sortOrder,
            language = lang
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
            snackbar.showSnackbar(if (ok) tr("備份好了：%s 條記錄，設置和模板也一起存了", lang).format(entries.size) else tr("備份失敗，請再試一次", lang))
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
                        tr("這個文件太大了，不像一份備份", lang)
                    } else {
                        when (
                            val parsed =
                                com.tuxunqr.android.data.FullBackup.parseBackup(text, lang)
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
                                    append(tr("恢復完成：新增 %s 條", lang).format(addedCount))
                                    val skipped = parsed.skipped +
                                        (parsed.entries.size - addedCount)
                                    if (skipped > 0) append(tr("，跳過 %s 條（重複或損壞）", lang).format(skipped))
                                    if (settingsRestored) append(tr("，設置已恢復", lang))
                                    if (templatesAdded > 0) {
                                        append(tr("，模板新增 %s 個", lang).format(templatesAdded))
                                    }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    tr("讀不了這個文件，請換一份備份試試", lang)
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
                    val text = HistoryExport.textFor(ext, rows, lang)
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
            snackbar.showSnackbar(if (ok) tr("已導出 %s 條記錄", lang).format(rows.size) else tr("導出失敗，請再試一次", lang))
        }
    }

    /**
     * Classic history page (v1.0.269 and earlier): the Scaffold
     * block moved out of the HistoryScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicHistoryLayout() {
        Scaffold(
            topBar = { BackTopBar(tr("歷史記錄", lang), onBack) },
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
                                tr("已選 %s 條", lang).format(selectedIds.size),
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
                                        // A single-delete undo still
                                        // pending for an entry in this
                                        // batch must not outlive it: its
                                        // snackbar promises a restore the
                                        // bulk delete already made
                                        // impossible (v1.0.289). Entries
                                        // outside the batch keep their
                                        // undo untouched.
                                        if (pendingDelete?.id in selectedIds) pendingDelete = null
                                        selectedIds = emptySet()
                                        selectMode = false
                                        scope.launch {
                                            snackbar.showSnackbar(tr("已刪除 %s 條記錄", lang).format(count))
                                        }
                                    },
                                    enabled = selectedIds.isNotEmpty()
                                ) {
                                    Text(
                                        tr("批量刪除", lang),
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
                                ) { Text(tr("導出所選", lang)) }
                                TextButton(onClick = {
                                    selectMode = false
                                    selectedIds = emptySet()
                                }) { Text(tr("退出多選", lang)) }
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
                                ) { Text(tr("批量收藏", lang)) }
                                TextButton(
                                    onClick = {
                                        onSetFavoriteMany(selectedIds, false)
                                        selectedIds = emptySet()
                                        selectMode = false
                                    },
                                    enabled = selectedIds.isNotEmpty()
                                ) { Text(tr("取消收藏", lang)) }
                                TextButton(
                                    onClick = {
                                        onSetPinnedMany(selectedIds, true)
                                        selectedIds = emptySet()
                                        selectMode = false
                                    },
                                    enabled = selectedIds.isNotEmpty()
                                ) { Text(tr("批量置頂", lang)) }
                                TextButton(
                                    onClick = {
                                        onSetPinnedMany(selectedIds, false)
                                        selectedIds = emptySet()
                                        selectMode = false
                                    },
                                    enabled = selectedIds.isNotEmpty()
                                ) { Text(tr("取消置頂", lang)) }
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
                            StatCell(tr("總數", lang), stats.total)
                            StatCell(tr("收藏", lang), stats.favorites)
                            StatCell(tr("今日", lang), stats.today)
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
                    label = { Text(tr("搜索記錄", lang)) },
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
                            label = { Text(item.displayName(lang)) }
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
                                label = { Text(tr("全部格式", lang)) }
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
                                            .displayName(format, lang)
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
                                            tr("全部時間", lang)
                                        com.tuxunqr.android.data.HistoryLogic.TimeRange.TODAY ->
                                            tr("今天", lang)
                                        com.tuxunqr.android.data.HistoryLogic.TimeRange.LAST_7_DAYS ->
                                            tr("近 7 天", lang)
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
                                            tr("最新優先", lang)
                                        com.tuxunqr.android.data.HistoryLogic.SortOrder.OLDEST ->
                                            tr("最早優先", lang)
                                        com.tuxunqr.android.data.HistoryLogic.SortOrder.FAVORITES_FIRST ->
                                            tr("收藏優先", lang)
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
                        Text(tr("備份", lang))
                    }
                    TextButton(onClick = {
                        restoreLauncher.launch(
                            arrayOf("application/json", "text/plain", "*/*")
                        )
                    }) {
                        Icon(Icons.Filled.Restore, contentDescription = null)
                        Text(tr("恢復", lang))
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
                            Text(tr("導出", lang))
                        }
                        TextButton(onClick = { confirmClear = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = null)
                            Text(tr("清空全部", lang))
                        }
                        if (!selectMode) {
                            TextButton(onClick = { selectMode = true }) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                Text(tr("多選", lang))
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
                                GroupHeader(tr("置頂", lang), pinnedEntries.size)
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
                                                .textFor(entry, lang),
                                            com.tuxunqr.android.data.HistoryCopyLogic
                                                .isSensitive(entry)
                                        )
                                        scope.launch {
                                            snackbar.showSnackbar(tr("已複製", lang))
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
                                                        entry.note,
                                                        lang
                                                    ),
                                                    lang
                                                )
                                    }
                                )
                            }
                        }
                        if (todayEntries.isNotEmpty()) {
                            item(key = "group-today") {
                                GroupHeader(tr("今天", lang), todayEntries.size)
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
                                                .textFor(entry, lang),
                                            com.tuxunqr.android.data.HistoryCopyLogic
                                                .isSensitive(entry)
                                        )
                                        scope.launch {
                                            snackbar.showSnackbar(tr("已複製", lang))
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
                                                        entry.note,
                                                        lang
                                                    ),
                                                    lang
                                                )
                                    }
                                )
                            }
                        }
                        if (earlierEntries.isNotEmpty()) {
                            item(key = "group-earlier") {
                                GroupHeader(tr("更早", lang), earlierEntries.size)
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
                                                .textFor(entry, lang),
                                            com.tuxunqr.android.data.HistoryCopyLogic
                                                .isSensitive(entry)
                                        )
                                        scope.launch {
                                            snackbar.showSnackbar(tr("已複製", lang))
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
                                                        entry.note,
                                                        lang
                                                    ),
                                                    lang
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
                                                .textFor(entry, lang),
                                            com.tuxunqr.android.data.HistoryCopyLogic
                                                .isSensitive(entry)
                                        )
                                        scope.launch {
                                            snackbar.showSnackbar(tr("已複製", lang))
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
                                                        entry.note,
                                                        lang
                                                    ),
                                                    lang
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
                title = { Text(tr("導出歷史記錄", lang)) },
                text = {
                    // Accessibility (v1.0.243): the three scope rows
                    // below are one radio group — mark it so TalkBack
                    // can announce "item X of 3".
                    Column(modifier = Modifier.selectableGroup()) {
                        Text(tr("選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。", lang))
                        Spacer(Modifier.height(12.dp))
                        ExportScopeRow(
                            label = tr("全部記錄（%s 條）", lang).format(entries.size),
                            selected = exportScope == HistoryExport.ExportScope.ALL,
                            enabled = true,
                            onClick = { exportScope = HistoryExport.ExportScope.ALL }
                        )
                        ExportScopeRow(
                            label = tr("目前篩選結果（%s 條）", lang).format(visible.size),
                            selected = exportScope == HistoryExport.ExportScope.FILTERED,
                            enabled = visible.isNotEmpty(),
                            onClick = { exportScope = HistoryExport.ExportScope.FILTERED }
                        )
                        ExportScopeRow(
                            label = tr("所選記錄（%s 條）", lang).format(selectedRowCount),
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
                        TextButton(onClick = { exportChoice = false }) { Text(tr("取消", lang)) }
                    }
                }
            )
        }

        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text(tr("清空全部記錄？", lang)) },
                text = { Text(tr("掃描和製作的歷史都會刪掉，刪了就找不回來了。", lang)) },
                confirmButton = {
                    Button(onClick = {
                        confirmClear = false
                        pendingDelete = null
                        onClear()
                    }) { Text(tr("清空", lang)) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClear = false }) { Text(tr("取消", lang)) }
                }
            )
        }
    }

    /**
     * New history page (v1.0.270, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — stats card,
     * search, four filter rows, backup / export rows, grouped
     * list and the two dialogs — redrawn under
     * MaterialExpressiveTheme with the expressive motion scheme,
     * emphasised titles, extra-large card shapes and a
     * staggered entrance. The colour scheme is the app's own
     * current four-theme palette, passed straight through.
     */
    @Composable
    fun ExpressiveHistoryLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(
                topBar = { BackTopBar(tr("歷史記錄", lang), onBack, expressive = true) },
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (selectMode) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(
                                    tr("已選 %s 條", lang).format(selectedIds.size),
                                    style = MaterialTheme.typography.titleSmallEmphasized
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                            val count = selectedIds.size
                                            onDeleteMany(selectedIds)
                                            // A single-delete undo still
                                            // pending for an entry in this
                                            // batch must not outlive it: its
                                            // snackbar promises a restore the
                                            // bulk delete already made
                                            // impossible (v1.0.289). Entries
                                            // outside the batch keep their
                                            // undo untouched.
                                            if (pendingDelete?.id in selectedIds) pendingDelete = null
                                            selectedIds = emptySet()
                                            selectMode = false
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已刪除 %s 條記錄", lang).format(count))
                                            }
                                        },
                                        enabled = selectedIds.isNotEmpty()
                                    ) {
                                        Text(
                                            tr("批量刪除", lang),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                            // Opens the export dialog with
                                            // the SELECTED scope preselected;
                                            // exporting is read-only, so the
                                            // selection survives it (v1.0.96).
                                            exportScope = HistoryExport.ExportScope.SELECTED
                                            exportChoice = true
                                        },
                                        enabled = selectedIds.isNotEmpty()
                                    ) { Text(tr("導出所選", lang)) }
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                        selectMode = false
                                        selectedIds = emptySet()
                                    }) { Text(tr("退出多選", lang)) }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                            onSetFavoriteMany(selectedIds, true)
                                            selectedIds = emptySet()
                                            selectMode = false
                                        },
                                        enabled = selectedIds.isNotEmpty()
                                    ) { Text(tr("批量收藏", lang)) }
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                            onSetFavoriteMany(selectedIds, false)
                                            selectedIds = emptySet()
                                            selectMode = false
                                        },
                                        enabled = selectedIds.isNotEmpty()
                                    ) { Text(tr("取消收藏", lang)) }
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                            onSetPinnedMany(selectedIds, true)
                                            selectedIds = emptySet()
                                            selectMode = false
                                        },
                                        enabled = selectedIds.isNotEmpty()
                                    ) { Text(tr("批量置頂", lang)) }
                                    TextButton(
                                        shapes = ButtonDefaults.shapes(),
                                        onClick = {
                                            onSetPinnedMany(selectedIds, false)
                                            selectedIds = emptySet()
                                            selectMode = false
                                        },
                                        enabled = selectedIds.isNotEmpty()
                                    ) { Text(tr("取消置頂", lang)) }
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
                        ExpressiveHistoryEnter(0) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                tr("數據", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    StatCell(tr("總數", lang), stats.total, expressive = true)
                                    StatCell(tr("收藏", lang), stats.favorites, expressive = true)
                                    StatCell(tr("今日", lang), stats.today, expressive = true)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                WeeklyChart(weekSeries)
                            }
                            if (formatDist.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                ) {
                                    FormatDistribution(formatDist)
                                }
                            }
                        }
                        }
                      }
                    }
                    item(key = "history-search") {
                    ExpressiveHistoryEnter(1) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(tr("搜索記錄", lang)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                    }
                    }
                    item(key = "history-type-chips") {
                    ExpressiveHistoryEnter(2) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(HistoryFilter.entries) { item ->
                            FilterChip(
                                selected = filter == item,
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    filter = item
                                },
                                label = { Text(item.displayName(lang)) }
                            )
                        }
                    }
                    }
                    }
                    }
                    if (formatOptions.isNotEmpty()) {
                      item(key = "history-format-chips") {
                        ExpressiveHistoryEnter(3) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    label = { Text(tr("全部格式", lang)) }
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
                                                .displayName(format, lang)
                                        )
                                    }
                                )
                            }
                        }
                        }
                        }
                      }
                    }
                    item(key = "history-time-chips") {
                    ExpressiveHistoryEnter(4) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                                tr("全部時間", lang)
                                            com.tuxunqr.android.data.HistoryLogic.TimeRange.TODAY ->
                                                tr("今天", lang)
                                            com.tuxunqr.android.data.HistoryLogic.TimeRange.LAST_7_DAYS ->
                                                tr("近 7 天", lang)
                                        }
                                    )
                                }
                            )
                        }
                    }
                    }
                    }
                    }
                    item(key = "history-sort-chips") {
                    ExpressiveHistoryEnter(5) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                                tr("最新優先", lang)
                                            com.tuxunqr.android.data.HistoryLogic.SortOrder.OLDEST ->
                                                tr("最早優先", lang)
                                            com.tuxunqr.android.data.HistoryLogic.SortOrder.FAVORITES_FIRST ->
                                                tr("收藏優先", lang)
                                        }
                                    )
                                }
                            )
                        }
                    }
                    }
                    }
                    }
                    item(key = "history-backup-row") {
                    ExpressiveHistoryEnter(6) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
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
                            Text(tr("備份", lang))
                        }
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {
                            restoreLauncher.launch(
                                arrayOf("application/json", "text/plain", "*/*")
                            )
                        }) {
                            Icon(Icons.Filled.Restore, contentDescription = null)
                            Text(tr("恢復", lang))
                        }
                    }
                    }
                    }
                    if (entries.isNotEmpty()) {
                      item(key = "history-ops-row") {
                        ExpressiveHistoryEnter(7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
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
                                Text(tr("導出", lang))
                            }
                            TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = { confirmClear = true }) {
                                Icon(Icons.Filled.Delete, contentDescription = null)
                                Text(tr("清空全部", lang))
                            }
                            if (!selectMode) {
                                TextButton(
                                    shapes = ButtonDefaults.shapes(),
                                    onClick = { selectMode = true }) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                    Text(tr("多選", lang))
                                }
                            }
                        }
                        }
                      }
                    }
                    if (visible.isEmpty()) {
                      item(key = "history-empty") {
                        ExpressiveHistoryEnter(8) {
                        Box(Modifier.fillParentMaxHeight(0.75f)) {
                        EmptyHistory(
                            expressive = true,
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
                      }
                    } else {
                            // Group headers only make sense in newest-first
                            // order; other sorts render one flat list.
                            if (sortOrder ==
                                com.tuxunqr.android.data.HistoryLogic.SortOrder.NEWEST
                            ) {
                            if (pinnedEntries.isNotEmpty()) {
                                item(key = "group-pinned") {
                                    ExpressiveHistoryEnter(9) {
                                    GroupHeader(tr("置頂", lang), pinnedEntries.size, expressive = true)
                                    }
                                }
                                items(pinnedEntries, key = { it.id }) { entry ->
                                    HistoryRow(
                                        entry = entry,
                                expressive = true,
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
                                                    .textFor(entry, lang),
                                                com.tuxunqr.android.data.HistoryCopyLogic
                                                    .isSensitive(entry)
                                            )
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已複製", lang))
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
                                                            entry.note,
                                                            lang
                                                        ),
                                                        lang
                                                    )
                                        }
                                    )
                                }
                            }
                            if (todayEntries.isNotEmpty()) {
                                item(key = "group-today") {
                                    ExpressiveHistoryEnter(10) {
                                    GroupHeader(tr("今天", lang), todayEntries.size, expressive = true)
                                    }
                                }
                                items(todayEntries, key = { it.id }) { entry ->
                                    HistoryRow(
                                        entry = entry,
                                expressive = true,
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
                                                    .textFor(entry, lang),
                                                com.tuxunqr.android.data.HistoryCopyLogic
                                                    .isSensitive(entry)
                                            )
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已複製", lang))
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
                                                            entry.note,
                                                            lang
                                                        ),
                                                        lang
                                                    )
                                        }
                                    )
                                }
                            }
                            if (earlierEntries.isNotEmpty()) {
                                item(key = "group-earlier") {
                                    ExpressiveHistoryEnter(11) {
                                    GroupHeader(tr("更早", lang), earlierEntries.size, expressive = true)
                                    }
                                }
                                items(earlierEntries, key = { it.id }) { entry ->
                                    HistoryRow(
                                        entry = entry,
                                expressive = true,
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
                                                    .textFor(entry, lang),
                                                com.tuxunqr.android.data.HistoryCopyLogic
                                                    .isSensitive(entry)
                                            )
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已複製", lang))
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
                                                            entry.note,
                                                            lang
                                                        ),
                                                        lang
                                                    )
                                        }
                                    )
                                }
                            }
                            } else {
                                items(visible, key = { it.id }) { entry ->
                                    HistoryRow(
                                        entry = entry,
                                expressive = true,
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
                                                    .textFor(entry, lang),
                                                com.tuxunqr.android.data.HistoryCopyLogic
                                                    .isSensitive(entry)
                                            )
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已複製", lang))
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
                                                            entry.note,
                                                            lang
                                                        ),
                                                        lang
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
                    shape = MaterialTheme.shapes.extraLarge,
                    title = { Text(tr("導出歷史記錄", lang), style = MaterialTheme.typography.titleMediumEmphasized) },
                    text = {
                        // Accessibility (v1.0.243): the three scope rows
                        // below are one radio group — mark it so TalkBack
                        // can announce "item X of 3".
                        Column(modifier = Modifier.selectableGroup()) {
                            Text(tr("選一種格式，接著挑保存位置。內容包括類型、格式、內容、時間和收藏，有備註時也會帶上備註。", lang))
                            Spacer(Modifier.height(12.dp))
                            ExportScopeRow(
                                label = tr("全部記錄（%s 條）", lang).format(entries.size),
                                selected = exportScope == HistoryExport.ExportScope.ALL,
                                enabled = true,
                                onClick = { exportScope = HistoryExport.ExportScope.ALL }
                            )
                            ExportScopeRow(
                                label = tr("目前篩選結果（%s 條）", lang).format(visible.size),
                                selected = exportScope == HistoryExport.ExportScope.FILTERED,
                                enabled = visible.isNotEmpty(),
                                onClick = { exportScope = HistoryExport.ExportScope.FILTERED }
                            )
                            ExportScopeRow(
                                label = tr("所選記錄（%s 條）", lang).format(selectedRowCount),
                                selected = exportScope == HistoryExport.ExportScope.SELECTED,
                                enabled = selectedRowCount > 0,
                                onClick = { exportScope = HistoryExport.ExportScope.SELECTED }
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            shapes = ButtonDefaults.shapes(),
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
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    exportChoice = false
                                    pendingExportRows = chosenRows
                                    pendingExportExt = "txt"
                                    exportLauncher.launch(HistoryExport.exportFileName(System.currentTimeMillis(), "txt"))
                                },
                                enabled = chosenRows.isNotEmpty()
                            ) { Text("TXT") }
                            TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = { exportChoice = false }) { Text(tr("取消", lang)) }
                        }
                    }
                )
            }

            if (confirmClear) {
                AlertDialog(
                    onDismissRequest = { confirmClear = false },
                    shape = MaterialTheme.shapes.extraLarge,
                    title = { Text(tr("清空全部記錄？", lang), style = MaterialTheme.typography.titleMediumEmphasized) },
                    text = { Text(tr("掃描和製作的歷史都會刪掉，刪了就找不回來了。", lang)) },
                    confirmButton = {
                        Button(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {
                            confirmClear = false
                            pendingDelete = null
                            onClear()
                        }) { Text(tr("清空", lang)) }
                    },
                    dismissButton = {
                        TextButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = { confirmClear = false }) { Text(tr("取消", lang)) }
                    }
                )
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveHistoryLayout()
    } else {
        ClassicHistoryLayout()
    }
}

/**
 * Staggered entrance for one history block (v1.0.270, reworked
 * v1.0.279 for the collapse): same look as before — fade in plus
 * a short rise, 300ms, 60ms more delay per block, runs once when
 * the history page opens — but collapse-proof. The v1.0.270
 * version drove the entrance through AnimatedVisibility +
 * MutableTransitionState, which folds to zero height after a state
 * change (.274 theme-page lesson, .275 fix). This version lays the
 * content out at full size always and only animates drawing: an
 * Animatable progress drives alpha and a graphicsLayer rise, so
 * even if the animation re-runs the layout can only fade in again,
 * never collapse.
 */
@Composable
private fun ExpressiveHistoryEnter(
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
private fun GroupHeader(label: String, count: Int, expressive: Boolean = false) {
    val lang = LocalAppLanguage.current
    Text(
        tr("%s · %s 條", lang).format(label, count),
        style = if (expressive) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall,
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
            // Accessibility (v1.0.243): a RadioButton with its own
            // onClick is a merging node of its own, so the parent
            // clickable cannot fold it in — TalkBack announced a
            // bare "radio button, selected" with no name. Lift the
            // click to the row with selectable(Role.RadioButton)
            // and leave the button itself click-less, so the row
            // reads as one stop: "label, radio button, selected".
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton
            ) {
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onClick()
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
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
    expressive: Boolean = false,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val lang = LocalAppLanguage.current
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
            if (filtered) tr("沒有符合條件的記錄", lang) else tr("還沒有記錄", lang),
            style = if (expressive) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (filtered) tr("記錄都還在，是被搜索或篩選擋住了。", lang) else tr("掃過的、做過的都會自動存在這裡。", lang),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (filtered) {
            Spacer(Modifier.height(16.dp))
            if (expressive) {
                Button(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onClearFilters()
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(tr("清除篩選", lang))
                }
            } else {
                Button(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onClearFilters()
                    },
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Text(tr("清除篩選", lang))
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
            if (expressive) {
                Button(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onScan()
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(tr("去掃一個", lang))
                }
            } else {
                Button(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onScan()
                    },
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Text(tr("去掃一個", lang))
                }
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
    val lang = LocalAppLanguage.current
    val max = com.tuxunqr.android.data.HistoryChartLogic.maxValue(series)
    val scanColor = MaterialTheme.colorScheme.primary
    val createColor = MaterialTheme.colorScheme.tertiary
    val weekdayFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = tr("近七天記錄圖表", lang) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(scanColor, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(6.dp))
            Text(
                tr("掃描", lang),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(16.dp))
            Box(Modifier.size(8.dp).background(createColor, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(6.dp))
            Text(
                tr("製作", lang),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                tr("近七天", lang),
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
                        if (index == series.lastIndex) tr("今天", lang)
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
    val lang = LocalAppLanguage.current
    val max = dist.maxOfOrNull { it.count } ?: 0
    val barColor = MaterialTheme.colorScheme.primary
    val summary = dist.joinToString(tr("、", lang)) {
        tr("%s %s 條", lang).format(
            com.tuxunqr.android.qr.FormatNames.displayName(it.format, lang),
            it.count
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = tr("格式分布：%s", lang).format(summary) },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            tr("格式分布", lang),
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
                    // The stored name is Traditional (v1.0.79 data
                    // layer); the row translates it like every
                    // other display site (v1.0.206 sweep: this row
                    // was showing Traditional in English/Simplified).
                    tr(row.displayName, lang),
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
private fun StatCell(label: String, value: Int, expressive: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = if (expressive) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleLarge)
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
    expressive: Boolean = false,
    onTogglePinned: () -> Unit = {},
    onRecreate: () -> Unit = {},
    onCopyContent: () -> Unit = {},
    onShareContent: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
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
            shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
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
                        val kindLabel = if (entry.kind == HistoryEntry.KIND_CREATE) tr("製作", lang) else tr("掃描", lang)
                        // Product barcodes add their GS1 registration
                        // place (v1.0.36); other entries are unchanged.
                        val gs1Suffix = com.tuxunqr.android.qr.Gs1Prefix
                            .historySuffix(entry.format, entry.content, lang)
                        // A failed check digit is worth row space
                        // even here (v1.0.76); a valid one is not.
                        val checkWarning = com.tuxunqr.android.qr.Gs1CheckDigit
                            .historyWarning(entry.format, entry.content, lang)
                        // An unencrypted http URL earns a warning
                        // here too (v1.0.78); https rows are unchanged.
                        val urlWarning = com.tuxunqr.android.qr.UrlParts
                            .historyWarning(entry.format, entry.content, lang)
                        // Payment collection codes say so on the
                        // row too (v1.0.104); other rows unchanged.
                        val paymentSuffix = com.tuxunqr.android.qr
                            .PaymentCodeLogic.historySuffix(entry.content, lang)
                        // Login-authorisation codes say so too
                        // (v1.0.128), same slot and shape; the two
                        // classifiers are mutually exclusive, so a
                        // row never grows both suffixes.
                        val loginSuffix = com.tuxunqr.android.qr
                            .LoginAuthLogic.historySuffix(entry.content, lang)
                        // Medical codes say so too (v1.0.225),
                        // same slot and shape; the three
                        // classifiers are mutually exclusive, so a
                        // row never grows two suffixes.
                        val medicalSuffix = com.tuxunqr.android.qr
                            .MedicalCodeLogic.historySuffix(
                                entry.content, entry.format, lang
                            )
                        Text(
                            "$kindLabel · " +
                                com.tuxunqr.android.qr.FormatNames.displayName(entry.format, lang) +
                                (gs1Suffix?.let { " · $it" } ?: "") +
                                (checkWarning?.let { " · $it" } ?: "") +
                                (urlWarning?.let { " · $it" } ?: "") +
                                (paymentSuffix?.let { " · $it" } ?: "") +
                                (loginSuffix?.let { " · $it" } ?: "") +
                                (medicalSuffix?.let { " · $it" } ?: "") +
                                " · $timeText"
                        )
                        // The entry's note rides one small line
                        // under the meta row (v1.0.51); note-less
                        // rows render exactly as before.
                        if (com.tuxunqr.android.data.NoteLogic.hasNote(entry.note)) {
                            Text(
                                tr("備註：", lang) + com.tuxunqr.android.data.NoteLogic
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
                                contentDescription = tr("已置頂", lang),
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
                            // Accessibility (v1.0.219): an unnamed
                            // checkbox announces bare "checkbox" —
                            // name it with the entry's own one-line
                            // content, the same string as the row
                            // headline, so it says which entry it is.
                            modifier = Modifier.semantics {
                                contentDescription =
                                    entry.content.replace("\n", " ")
                            },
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
                                    contentDescription = tr("再做一個", lang)
                                )
                            }
                        }
                        IconButton(onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            onToggleFavorite()
                        }) {
                            Icon(
                                if (entry.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (entry.favorite) tr("取消收藏", lang) else tr("收藏", lang),
                                tint = if (entry.favorite) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            onDelete()
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = tr("刪除", lang))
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
                            text = { Text(tr("打開", lang)) },
                            leadingIcon = {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onClick() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.COPY ->
                        DropdownMenuItem(
                            text = { Text(tr("複製內容", lang)) },
                            leadingIcon = {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onCopyContent() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.SHARE ->
                        DropdownMenuItem(
                            text = { Text(tr("分享內容", lang)) },
                            leadingIcon = {
                                Icon(Icons.Filled.Share, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onShareContent() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.TOGGLE_FAVORITE ->
                        DropdownMenuItem(
                            text = {
                                Text(if (entry.favorite) tr("取消收藏", lang) else tr("收藏", lang))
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
                                Text(if (entry.pinned) tr("取消置頂", lang) else tr("置頂", lang))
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
                            text = { Text(tr("再做一個", lang)) },
                            leadingIcon = {
                                Icon(Icons.Filled.Replay, contentDescription = null)
                            },
                            onClick = { com.tuxunqr.android.util.Feedback.lightTap(context); menuOpen = false; onRecreate() }
                        )
                    com.tuxunqr.android.data.HistoryMenuLogic.Action.DELETE ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    tr("刪除", lang),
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
