package com.tuxunqr.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.data.HistoryEntry
import com.tuxunqr.android.ui.components.BackTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** History: scans and creations, searchable, deletable, tappable. */
@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    onBack: () -> Unit,
    onOpenScan: (HistoryEntry) -> Unit,
    onOpenCreate: (HistoryEntry) -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onClear: () -> Unit,
    onScan: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    var query by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }

    // A deletion only commits once the undo snackbar goes away.
    LaunchedEffect(pendingDelete) {
        val entry = pendingDelete ?: return@LaunchedEffect
        val result = snackbar.showSnackbar("已刪除一條記錄", actionLabel = "撤銷")
        if (result != SnackbarResult.ActionPerformed) {
            onDelete(entry)
        }
        if (pendingDelete == entry) pendingDelete = null
    }

    val visible = entries
        .filter { it.id != pendingDelete?.id }
        .filter { query.isBlank() || it.content.contains(query, ignoreCase = true) }

    Scaffold(
        topBar = { BackTopBar("歷史記錄", onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索記錄") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (entries.isNotEmpty()) {
                Row2ClearButton { confirmClear = true }
            }
            if (visible.isEmpty()) {
                EmptyHistory(onScan = onScan, hasAny = entries.isNotEmpty())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.id }) { entry ->
                        HistoryRow(
                            entry = entry,
                            modifier = Modifier.animateItem(),
                            onClick = {
                                if (entry.kind == HistoryEntry.KIND_CREATE) {
                                    onOpenCreate(entry)
                                } else {
                                    onOpenScan(entry)
                                }
                            },
                            onDelete = {
                                pendingDelete?.let { onDelete(it) }
                                pendingDelete = entry
                            }
                        )
                    }
                }
            }
        }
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
private fun Row2ClearButton(onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(onClick = onClick) {
            Icon(Icons.Filled.Delete, contentDescription = null)
            Text("清空全部")
        }
    }
}

@Composable
private fun EmptyHistory(onScan: () -> Unit, hasAny: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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
            if (hasAny) "沒有符合搜索的記錄" else "還沒有記錄",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (hasAny) "換個關鍵詞試試。" else "掃過的、做過的都會自動存在這裡。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!hasAny) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onScan, shape = MaterialTheme.shapes.extraLarge) {
                Text("去掃一個")
            }
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val timeText = remember(entry.timestamp) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(entry.timestamp))
    }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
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
                val kindLabel = if (entry.kind == HistoryEntry.KIND_CREATE) "製作" else "掃描"
                Text("$kindLabel · ${entry.format ?: "QR_CODE"} · $timeText")
            },
            leadingContent = {
                Icon(
                    if (entry.kind == HistoryEntry.KIND_CREATE) Icons.Filled.QrCode2
                    else Icons.Filled.QrCodeScanner,
                    contentDescription = null
                )
            },
            trailingContent = {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "刪除")
                }
            }
        )
    }
}
