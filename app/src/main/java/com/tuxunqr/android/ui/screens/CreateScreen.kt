package com.tuxunqr.android.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.util.Actions
import kotlinx.coroutines.launch

private enum class CreateType(val label: String) {
    TEXT("文字"),
    URL("網址"),
    WIFI("WiFi"),
    CONTACT("名片")
}

/** 製作QR: build a QR from text / URL / Wi-Fi / contact, save or share it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var type by remember { mutableStateOf(CreateType.TEXT) }
    var text by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var ssid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var wifiSecurity by remember { mutableStateOf("WPA") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }

    var generatedText by remember { mutableStateOf<String?>(null) }
    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val canGenerate = when (type) {
        CreateType.TEXT -> text.isNotBlank()
        CreateType.URL -> url.isNotBlank()
        CreateType.WIFI -> ssid.isNotBlank()
        CreateType.CONTACT -> name.isNotBlank()
    }

    Scaffold(
        topBar = { BackTopBar("製作QR", onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CreateType.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = type == item,
                        onClick = {
                            type = item
                            generatedText = null
                            generatedBitmap = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = CreateType.entries.size
                        )
                    ) {
                        Text(item.label)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            AnimatedContent(
                targetState = type,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "createForm"
            ) { current ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (current) {
                        CreateType.TEXT -> {
                            Field(value = text, onValueChange = { text = it }, label = "文字內容", multiLine = true)
                        }
                        CreateType.URL -> {
                            Field(value = url, onValueChange = { url = it }, label = "網址（可不寫 https://）")
                        }
                        CreateType.WIFI -> {
                            Field(value = ssid, onValueChange = { ssid = it }, label = "WiFi 名稱（SSID）")
                            Field(value = wifiPassword, onValueChange = { wifiPassword = it }, label = "WiFi 密碼")
                            SecurityDropdown(selected = wifiSecurity, onSelect = { wifiSecurity = it })
                        }
                        CreateType.CONTACT -> {
                            Field(value = name, onValueChange = { name = it }, label = "姓名")
                            Field(value = phone, onValueChange = { phone = it }, label = "電話（可選）")
                            Field(value = email, onValueChange = { email = it }, label = "郵箱（可選）")
                            Field(value = org, onValueChange = { org = it }, label = "公司（可選）")
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val payload = when (type) {
                        CreateType.TEXT -> text
                        CreateType.URL -> QrBuilders.normalizeUrlInput(url)
                        CreateType.WIFI -> QrBuilders.buildWifi(ssid, wifiPassword.ifBlank { null }, wifiSecurity)
                        CreateType.CONTACT -> QrBuilders.buildVCard(
                            name,
                            phone.ifBlank { null },
                            email.ifBlank { null },
                            org.ifBlank { null }
                        )
                    }
                    try {
                        generatedBitmap = QrAndroid.matrixToBitmap(QrCodec.encodeQrMatrix(payload))
                        generatedText = payload
                        onCreated(payload)
                    } catch (e: Exception) {
                        scope.launch { snackbar.showSnackbar("內容太長，這張 QR 裝不下") }
                    }
                },
                enabled = canGenerate,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text("生成 QR 碼", style = MaterialTheme.typography.titleMedium)
            }

            AnimatedVisibility(
                visible = generatedBitmap != null,
                enter = scaleIn(initialScale = 0.85f) + fadeIn()
            ) {
                Column {
                    Spacer(Modifier.height(24.dp))
                    QrBitmapCard(bitmap = generatedBitmap)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalButton(
                            onClick = {
                                val bmp = generatedBitmap ?: return@FilledTonalButton
                                val ok = Actions.saveBitmapToGallery(
                                    context, bmp, "tuxunqr-${System.currentTimeMillis()}.png"
                                )
                                scope.launch {
                                    snackbar.showSnackbar(
                                        if (ok) "已保存到相冊 Pictures/TuxunQR" else "保存失敗"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) { Text("保存到相冊") }
                        FilledTonalButton(
                            onClick = {
                                generatedBitmap?.let { Actions.shareBitmap(context, it) }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) { Text("分享") }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    multiLine: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        minLines = if (multiLine) 3 else 1,
        shape = MaterialTheme.shapes.medium
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecurityDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("WPA", "WEP", "nopass")
    val labels = mapOf("WPA" to "WPA/WPA2（最常用）", "WEP" to "WEP（老舊）", "nopass" to "無密碼")
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = labels[selected] ?: selected,
            onValueChange = { },
            readOnly = true,
            label = { Text("加密方式") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = MaterialTheme.shapes.medium
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(labels[option] ?: option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** White rounded card holding a generated QR bitmap. */
@Composable
fun QrBitmapCard(bitmap: Bitmap?) {
    if (bitmap == null) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "生成的 QR 碼",
                modifier = Modifier.size(240.dp)
            )
        }
    }
}

/** Reopen a created QR from history: big image + raw text + save/share. */
@Composable
fun QrViewScreen(text: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val bitmap = remember(text) {
        try {
            QrAndroid.matrixToBitmap(QrCodec.encodeQrMatrix(text))
        } catch (e: Exception) {
            null
        }
    }
    Scaffold(
        topBar = { BackTopBar("查看 QR 碼", onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            QrBitmapCard(bitmap = bitmap)
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = {
                        val bmp = bitmap ?: return@FilledTonalButton
                        val ok = Actions.saveBitmapToGallery(
                            context, bmp, "tuxunqr-${System.currentTimeMillis()}.png"
                        )
                        scope.launch {
                            snackbar.showSnackbar(if (ok) "已保存到相冊" else "保存失敗")
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text("保存到相冊") }
                FilledTonalButton(
                    onClick = { bitmap?.let { Actions.shareBitmap(context, it) } },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text("分享") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
