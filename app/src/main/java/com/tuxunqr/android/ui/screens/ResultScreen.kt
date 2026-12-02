package com.tuxunqr.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.util.Actions
import kotlinx.coroutines.launch

/** Shows a decoded payload and the actions that make sense for its type. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(
    content: ScanContent,
    format: String? = null,
    /** Decoder metadata of the fresh decode (v1.0.85); empty for
     *  results reopened from history, which hides the section. */
    metadata: Map<String, String> = emptyMap(),
    onBack: () -> Unit,
    onScanAgain: () -> Unit = {},
    onEditAsText: (String) -> Unit = {},
    /** The backing history entry's note; null hides the note
     *  section entirely (result not tied to a history entry). */
    note: String? = null,
    onNoteChange: (String) -> Unit = {},
    /** The backing entry's pinned state; null hides the pin row
     *  entirely (same gate as [note]). */
    pinned: Boolean? = null,
    onPinnedChange: (Boolean) -> Unit = {},
    /** Initial 1D height tier for the same-code card (the create
     *  draft's saved choice); adjustable on this page without
     *  writing back to the draft. */
    barcodeHeightTier: String =
        com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_HEIGHT_TIER,
    /** Payment auto-open (v1.0.105): the App passes true only when
     *  the user's opt-in setting is on AND this result is a fresh
     *  decode; the jump then happens once, on entry. */
    autoOpenPayment: Boolean = false
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // An unencrypted (http) URL asks once before opening;
    // anything else opens straight away, as before.
    var confirmHttpOpen by remember { mutableStateOf(false) }

    // Encrypted envelopes (v1.0.107) gate the whole page behind
    // a password prompt; once unlocked, the plaintext is
    // reclassified and the page continues as that content. The
    // password lives only in the prompt's own state — it is
    // never written anywhere.
    var unlockedContent by remember(content.raw) {
        mutableStateOf<ScanContent?>(null)
    }
    if (content is ScanContent.Encrypted && unlockedContent == null) {
        UnlockPane(
            envelope = content.raw,
            onBack = onBack,
            onUnlocked = { plain ->
                unlockedContent =
                    com.tuxunqr.android.qr.classifyContent(plain, format)
                // One clear notice per unlock session (v1.0.122),
                // shown before any exit can happen: from here on
                // the page shows plaintext, and anything copied or
                // shared leaves the password's protection. It does
                // not block or ask again.
                scope.launch {
                    snackbar.showSnackbar(
                        "已解開：下面是明文，複製或分享出去就不再受密碼保護"
                    )
                }
            }
        )
        return
    }
    val content: ScanContent = unlockedContent ?: content

    val typeLabel = when (content) {
        is ScanContent.Url -> "網址"
        is ScanContent.Wifi -> "WiFi"
        is ScanContent.Contact -> "名片"
        is ScanContent.Phone -> "電話"
        is ScanContent.Email -> "郵箱"
        is ScanContent.Sms -> "短信"
        is ScanContent.Geo -> "位置"
        is ScanContent.CalendarEvent -> "日曆事件"
        is ScanContent.PlainText -> "文字"
        is ScanContent.Encrypted -> "加密內容"
        is ScanContent.LoginAuth -> "登錄授權碼 · ${content.platform}"
    }
    // The real symbology that was scanned (QR, Data Matrix, PDF417,
    // ...), shown in human words — never a hardcoded "QR_CODE".
    val formatLabel = com.tuxunqr.android.qr.FormatNames.displayName(
        format ?: (content as? ScanContent.PlainText)?.format
    )
    // Product barcodes also get a GS1 registration-place line
    // (v1.0.36): where the barcode number was issued — not where
    // the product was made. Null for everything else.
    val effectiveFormat = format ?: (content as? ScanContent.PlainText)?.format
    val gs1Place = com.tuxunqr.android.qr.Gs1Prefix.registrationPlace(
        effectiveFormat, content.raw
    )
    val gs1Special = if (gs1Place == null) {
        com.tuxunqr.android.qr.Gs1Prefix.specialKind(effectiveFormat, content.raw)
    } else {
        null
    }
    // Check-digit verdict for product barcodes (v1.0.76): an
    // independent GS1 recomputation shown next to the GS1
    // lines — see Gs1CheckDigit for the honest basis (the
    // decoder already enforces the same check).
    val gs1Check = com.tuxunqr.android.qr.Gs1CheckDigit.cardValue(
        effectiveFormat, content.raw
    )

    // Payment collection code, if this content is one (v1.0.104).
    val paymentKind = remember(content.raw) {
        com.tuxunqr.android.qr.PaymentCodeLogic.detect(content.raw)
    }

    // Medical / drug code, if this content is one (v1.0.170):
    // a drug traceability code or a GS1 UDI — named and, for
    // UDI, taken apart into its fields. Identification only;
    // the card says plainly the app cannot check authenticity.
    val medicalHit = remember(content.raw, effectiveFormat) {
        com.tuxunqr.android.qr.MedicalCodeLogic.detect(
            content.raw, effectiveFormat
        )
    }

    // The banner button and the auto-open share this one action:
    // Alipay jumps straight to the payment page through its
    // published entry; WeChat / UnionPay only open the app (no
    // public direct entry exists), and a missing app is reported
    // honestly instead of faked.
    fun runPaymentAction() {
        val kind = paymentKind ?: return
        val ok = when (kind) {
            com.tuxunqr.android.qr.PaymentCodeLogic.Kind.ALIPAY ->
                Actions.openAlipayPayment(context, content.raw)
            com.tuxunqr.android.qr.PaymentCodeLogic.Kind.WECHAT ->
                Actions.openApp(context, "com.tencent.mm")
            com.tuxunqr.android.qr.PaymentCodeLogic.Kind.UNIONPAY ->
                Actions.openApp(context, "com.unionpay")
        }
        if (!ok) {
            scope.launch {
                snackbar.showSnackbar(
                    when (kind) {
                        com.tuxunqr.android.qr.PaymentCodeLogic
                            .Kind.ALIPAY ->
                            "沒有裝支付寶，或這個版本不支持這樣打開"
                        com.tuxunqr.android.qr.PaymentCodeLogic
                            .Kind.WECHAT -> "沒有裝微信"
                        com.tuxunqr.android.qr.PaymentCodeLogic
                            .Kind.UNIONPAY -> "沒有裝雲閃付"
                    }
                )
            }
        }
    }

    // Auto-open fires once per fresh result, never on recomposition
    // or when a result is reopened from history (the App only sets
    // the flag for fresh decodes with the setting on).
    LaunchedEffect(content.raw) {
        // Plaintext that came out of an unlock never auto-opens
        // (v1.0.122): the effect re-runs when the content swaps
        // from envelope to plaintext, and the user tapped to
        // *view*, not to open — a payment link inside an envelope
        // must not leave the page by itself. The manual payment
        // banner stays available.
        if (autoOpenPayment && unlockedContent == null &&
            paymentKind != null
        ) {
            runPaymentAction()
        }
    }

    Scaffold(
        topBar = { BackTopBar("掃描結果", onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            AssistChip(
                onClick = { },
                // Display-only badge (never an action): strip the
                // button semantics so a screen reader reads it as
                // plain text instead of a button that does nothing.
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "$typeLabel · $formatLabel"
                },
                label = { Text("$typeLabel · $formatLabel") }
            )
            Spacer(Modifier.height(16.dp))

            // Payment collection codes get a banner of their own
            // (v1.0.104): what it is, what the button will do, and
            // an honest failure message when the app is missing.
            if (paymentKind != null) {
                val isAlipay = paymentKind ==
                    com.tuxunqr.android.qr.PaymentCodeLogic.Kind.ALIPAY
                val isWechat = paymentKind ==
                    com.tuxunqr.android.qr.PaymentCodeLogic.Kind.WECHAT
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Payments,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "這是" + com.tuxunqr.android.qr
                                    .PaymentCodeLogic
                                    .kindLabel(paymentKind),
                                style = MaterialTheme.typography
                                    .titleMedium
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when {
                                isAlipay ->
                                    "用支付寶付款會直接跳到這個碼的" +
                                        "付款頁；沒有裝支付寶會如實" +
                                        "告訴你。"
                                isWechat ->
                                    "微信沒有開放直達付款的入口，" +
                                        "只能幫你打開微信，付款請在" +
                                        "微信裡對著這個碼完成。"
                                else ->
                                    "點按鈕打開雲閃付付款；沒有裝" +
                                        "雲閃付會如實告訴你。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                com.tuxunqr.android.util.Feedback
                                    .lightTap(context)
                                runPaymentAction()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                when {
                                    isAlipay -> "用支付寶付款"
                                    isWechat -> "打開微信"
                                    else -> "打開雲閃付"
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Medical / drug codes get an identification card
            // (v1.0.170): what the code is, the fields inside it
            // for a UDI, and the honest limit — format only,
            // no authenticity check is possible offline.
            if (medicalHit != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            when (medicalHit) {
                                is com.tuxunqr.android.qr
                                    .MedicalCodeLogic.Hit.DrugTrace ->
                                    "這是藥品追溯碼"
                                is com.tuxunqr.android.qr
                                    .MedicalCodeLogic.Hit.Udi ->
                                    "這是醫療器械 UDI（GS1）"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (medicalHit is com.tuxunqr.android.qr
                                .MedicalCodeLogic.Hit.Udi
                        ) {
                            val fields = medicalHit.fields
                            Spacer(Modifier.height(10.dp))
                            listOfNotNull(
                                "產品編號（GTIN）" to fields.gtin,
                                fields.lot?.let { "批號" to it },
                                fields.serial?.let { "序列號" to it },
                                com.tuxunqr.android.qr.MedicalCodeLogic
                                    .gs1DateDisplay(fields.expiry)
                                    ?.let { "有效期" to it },
                                com.tuxunqr.android.qr.MedicalCodeLogic
                                    .gs1DateDisplay(fields.productionDate)
                                    ?.let { "生產日期" to it }
                            ).forEach { (label, value) ->
                                Text(
                                    label,
                                    style = MaterialTheme.typography
                                        .labelLarge,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                )
                                Text(
                                    value,
                                    style = MaterialTheme.typography
                                        .bodyLarge
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when (medicalHit) {
                                is com.tuxunqr.android.qr
                                    .MedicalCodeLogic.Hit.DrugTrace ->
                                    "這是印在藥品包裝上的追溯碼（電子監管碼），" +
                                        "一盒一碼。本 App 只能辨識格式，查不了" +
                                        "真偽和流向；要查請用「碼上放心」等官方渠道。"
                                is com.tuxunqr.android.qr
                                    .MedicalCodeLogic.Hit.Udi ->
                                    "這是按 GS1 標準編的唯一標識，醫療器械的 " +
                                        "UDI 和部分藥品追溯碼都用這個格式。" +
                                        "本 App 只拆解字段，不聯網核驗。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            if (gs1Place != null || gs1Special != null || gs1Check != null) {
                InfoCard(
                    lines = listOfNotNull(
                        gs1Place?.let { "條碼註冊地" to it },
                        gs1Special?.let { "條碼種類" to it },
                        gs1Check?.let { "校驗位" to it }
                    )
                )
                Spacer(Modifier.height(16.dp))
            }

            when (content) {
                is ScanContent.Wifi -> {
                    InfoCard(
                        lines = listOf(
                            "名稱" to content.ssid,
                            "密碼" to (content.password ?: "（無密碼）"),
                            "加密" to content.security
                        )
                    )
                }
                is ScanContent.Contact -> {
                    InfoCard(
                        lines = buildList {
                            add("姓名" to content.name)
                            content.phones.forEach { add("電話" to it) }
                            content.emails.forEach { add("郵箱" to it) }
                            content.org?.takeIf { it.isNotBlank() }?.let { add("公司" to it) }
                            content.address?.takeIf { it.isNotBlank() }?.let { add("地址" to it) }
                            content.url?.takeIf { it.isNotBlank() }?.let { add("網址" to it) }
                            content.note?.takeIf { it.isNotBlank() }?.let { add("備註" to it) }
                        }
                    )
                }
                is ScanContent.Phone -> {
                    InfoCard(lines = listOf("號碼" to content.number))
                }
                is ScanContent.Email -> {
                    InfoCard(
                        lines = buildList {
                            add("郵箱" to content.address)
                            content.subject?.takeIf { it.isNotBlank() }?.let { add("主題" to it) }
                            content.body?.takeIf { it.isNotBlank() }?.let { add("正文" to it) }
                        }
                    )
                }
                is ScanContent.Sms -> {
                    InfoCard(
                        lines = buildList {
                            add("號碼" to content.number)
                            content.body?.takeIf { it.isNotBlank() }?.let { add("內容" to it) }
                        }
                    )
                }
                is ScanContent.Geo -> {
                    InfoCard(
                        lines = buildList {
                            add("緯度" to content.latitude.toString())
                            add("經度" to content.longitude.toString())
                            content.query?.takeIf { it.isNotBlank() }?.let { add("地點" to it) }
                        }
                    )
                }
                is ScanContent.CalendarEvent -> {
                    // All-day events show dates, not moments, and
                    // their end date is the last covered day (the
                    // stored end is exclusive) — same assembly the
                    // add-to-calendar intent uses.
                    val insertFields =
                        com.tuxunqr.android.qr.CalendarInsertLogic.fieldsFor(content)
                    InfoCard(
                        lines = buildList {
                            add("標題" to content.title)
                            if (insertFields.allDay) {
                                add("時間" to "全天")
                                insertFields.beginMs?.let {
                                    add("開始日期" to formatDate(it))
                                }
                                com.tuxunqr.android.qr.CalendarInsertLogic
                                    .lastDayMs(insertFields)?.let {
                                        add("結束日期" to formatDate(it))
                                    }
                            } else {
                                content.beginMs?.let { add("開始" to formatTime(it)) }
                                content.endMs?.let { add("結束" to formatTime(it)) }
                            }
                            content.location?.takeIf { it.isNotBlank() }?.let { add("地點" to it) }
                            content.description?.takeIf { it.isNotBlank() }
                                ?.let { add("備註" to it) }
                        }
                    )
                }
                is ScanContent.Url -> {
                    RawTextCard(content.raw)
                    // Scheme + host breakdown (v1.0.78), from the
                    // single UrlParts implementation; an
                    // unparseable URL keeps just the raw card.
                    val urlLines =
                        com.tuxunqr.android.qr.UrlParts.cardLines(content.url)
                    if (urlLines != null) {
                        Spacer(Modifier.height(16.dp))
                        InfoCard(lines = urlLines)
                    }
                }
                else -> {
                    RawTextCard(content.raw)
                }
            }

            // Scan info (v1.0.85): what the decoder itself
            // reported about this decode — error-correction
            // level, supplement digits, repairs it had to make.
            // Only fresh decodes carry metadata; a result
            // reopened from history has none and the whole
            // section stays out, like it was never there.
            val scanInfoLines = com.tuxunqr.android.qr.ScanInfoLogic
                .displayLines(effectiveFormat, metadata)
            if (scanInfoLines.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text("掃描資訊", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                InfoCard(lines = scanInfoLines)
            }

            // Multi-line raw text (plain text / URL results shown as
            // one blob) gets a line-by-line copy section: one card
            // per line, tap to copy exactly that line.
            if (content is ScanContent.PlainText || content is ScanContent.Url) {
                if (com.tuxunqr.android.qr.LineCopyLogic.hasMultipleLines(content.raw)) {
                    val copyLines =
                        com.tuxunqr.android.qr.LineCopyLogic.linesOf(content.raw)
                    val overflow =
                        com.tuxunqr.android.qr.LineCopyLogic.overflowCount(content.raw)
                    Spacer(Modifier.height(20.dp))
                    Text("分行複製", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "點一行就複製那一行",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        copyLines.forEach { line ->
                            Card(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback
                                        .lightTap(context)
                                    Actions.copyText(
                                        context, line.full,
                                        com.tuxunqr.android.qr.ClipboardLogic
                                            .isSensitive(content)
                                    )
                                    scope.launch {
                                        snackbar.showSnackbar("已複製第 ${line.number} 行")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = 16.dp, vertical = 12.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "第 ${line.number} 行",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        line.preview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (overflow > 0) {
                            Text(
                                "還有 $overflow 行沒有列出，整段複製可以一次複製全部",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Pin (v1.0.81) and note (v1.0.51) share one group
            // card, 「這條記錄」 (v1.0.102): they both act on the
            // backing history entry, and as two floating cards
            // they read as stray fragments of the action wall
            // below. Either section alone still gets the card;
            // neither means no card at all. Both render bare
            // inside it, divided by a hairline.
            if (pinned != null || note != null) {
                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor =
                            MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column {
                        Text(
                            "這條記錄",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                start = 16.dp, top = 16.dp, end = 16.dp
                            )
                        )
                        if (pinned != null) {
                            com.tuxunqr.android.ui.components.PinSection(
                                pinned = pinned,
                                bare = true,
                                onToggle = { now ->
                                    onPinnedChange(now)
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            if (now) "已置頂" else "已取消置頂"
                                        )
                                    }
                                }
                            )
                        }
                        if (pinned != null && note != null) {
                            androidx.compose.material3.HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        if (note != null) {
                            com.tuxunqr.android.ui.components.NoteSection(
                                note = note,
                                bare = true,
                                onSave = { saved ->
                                    onNoteChange(saved)
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            if (saved.isBlank()) {
                                                "備註已清除"
                                            } else {
                                                "備註已保存"
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Primary action per type
            when (content) {
                is ScanContent.Url -> BigAction("打開網址") {
                    if (com.tuxunqr.android.qr.UrlParts
                            .isUnencryptedHttp(content.url)
                    ) {
                        confirmHttpOpen = true
                    } else if (!Actions.openUrl(context, content.url)) {
                        scope.launch { snackbar.showSnackbar("沒有能打開這個網址的 App") }
                    }
                }
                is ScanContent.Wifi -> BigAction("連接這個 WiFi") {
                    Actions.connectWifi(context, content) { ok ->
                        scope.launch {
                            if (ok) {
                                snackbar.showSnackbar("已連接 ${content.ssid}")
                            } else {
                                snackbar.showSnackbar("系統沒能連上，可以複製密碼後到系統設置裡手動連接")
                            }
                        }
                    }
                }
                is ScanContent.Contact -> BigAction("存到聯繫人") {
                    if (!Actions.saveContact(context, content)) {
                        scope.launch { snackbar.showSnackbar("沒有找到聯繫人 App") }
                    }
                }
                is ScanContent.Phone -> BigAction("撥打電話") {
                    if (!Actions.dial(context, content.number)) {
                        scope.launch { snackbar.showSnackbar("沒有能撥號的 App") }
                    }
                }
                is ScanContent.Email -> BigAction("寫郵件") {
                    if (!Actions.sendEmail(context, content)) {
                        scope.launch { snackbar.showSnackbar("沒有找到郵件 App") }
                    }
                }
                is ScanContent.Sms -> BigAction("發短信") {
                    if (!Actions.sendSms(context, content)) {
                        scope.launch { snackbar.showSnackbar("沒有找到短信 App") }
                    }
                }
                is ScanContent.Geo -> BigAction("在地圖打開") {
                    if (!Actions.openGeo(context, content)) {
                        scope.launch { snackbar.showSnackbar("沒有找到地圖 App") }
                    }
                }
                is ScanContent.CalendarEvent -> BigAction("加入日曆") {
                    if (!Actions.addCalendarEvent(context, content)) {
                        scope.launch { snackbar.showSnackbar("沒有找到日曆 App") }
                    }
                }
                is ScanContent.Encrypted -> BigAction("已加密") { }
                // Never rendered: login-authorisation content is
                // intercepted by the app dispatch (v1.0.121) and
                // gets its own explain page instead of this one.
                is ScanContent.LoginAuth -> BigAction("登錄授權碼") { }
                is ScanContent.PlainText -> BigAction("複製") {
                    Actions.copyText(
                        context, content.raw,
                        com.tuxunqr.android.qr.ClipboardLogic
                            .isSensitive(content)
                    )
                    scope.launch { snackbar.showSnackbar("已複製") }
                }
            }

            Spacer(Modifier.height(12.dp))
            // Secondary actions as an icon grid (v1.0.102): the
            // wall of identical full-width capsules became small
            // tiles — icon over label — so the primary action
            // above is the page's one loud element. Every action
            // from the capsule wall is here: same labels, same
            // behaviour, same order.
            // Recreate-the-same-code state (used by the 生成同款碼
            // tile and its expansion below the grid).
            var showRecreate by remember { mutableStateOf(false) }
            var recreateBitmap by remember {
                mutableStateOf<android.graphics.Bitmap?>(null)
            }
            var recreateWide by remember { mutableStateOf(false) }
            var recreateFormat by remember {
                mutableStateOf<String?>(null)
            }
            var barcodeHeight by remember {
                mutableStateOf(
                    com.tuxunqr.android.qr.ImageSizeLogic
                        .normalizeHeightTier(barcodeHeightTier)
                )
            }
            val tiles = mutableListOf<Triple<ImageVector, String, () -> Unit>>()
            tiles += Triple(Icons.Filled.QrCodeScanner, "再掃一個") {
                onScanAgain()
            }
            // A bare phone number or email address can also be
            // saved as a contact (a business card already has
            // that as its primary action). ContactSaveLogic
            // decides which types offer it.
            val contactPrefill =
                com.tuxunqr.android.qr.ContactSaveLogic.prefillFor(content)
            if (contactPrefill != null) {
                tiles += Triple(Icons.Filled.PersonAdd, "存為聯繫人") {
                    if (!Actions.saveContactPrefill(context, contactPrefill)) {
                        scope.launch {
                            snackbar.showSnackbar("沒有找到聯繫人 App")
                        }
                    }
                }
            }
            if (content is ScanContent.Wifi) {
                // Copy-password only exists when there is a
                // password: on an open network it would copy an
                // empty string and still claim success.
                content.password?.takeIf { it.isNotBlank() }?.let { password ->
                    tiles += Triple(Icons.Filled.Key, "複製密碼") {
                        Actions.copyText(context, password, sensitive = true)
                        scope.launch { snackbar.showSnackbar("密碼已複製") }
                    }
                }
                tiles += Triple(Icons.Filled.Settings, "打開系統 WiFi 設置") {
                    Actions.openWifiSettings(context)
                }
            }
            if (content !is ScanContent.PlainText) {
                // Copy-all copies the same human-readable text
                // the Share button below sends (ShareTextLogic,
                // the one assembly), not the raw machine payload
                // (v1.0.94). URLs pass through textFor verbatim,
                // so they still copy the raw address as before.
                tiles += Triple(Icons.Filled.ContentCopy, "複製全部") {
                    Actions.copyText(
                        context,
                        com.tuxunqr.android.qr.ShareTextLogic.textFor(
                            content, format, note ?: ""
                        ),
                        com.tuxunqr.android.qr.ClipboardLogic
                            .isSensitive(content)
                    )
                    scope.launch { snackbar.showSnackbar("已複製") }
                }
            }
            tiles += Triple(Icons.Filled.Share, "分享") {
                // Structured results share human-readable lines
                // (ShareTextLogic, same fields as the card image);
                // text/URL keep sharing the raw payload verbatim.
                Actions.shareText(
                    context,
                    com.tuxunqr.android.qr.ShareTextLogic.textFor(
                        content, format, note ?: ""
                    )
                )
            }
            // Plain text / URL results can be carried into the
            // create page's text form for a quick edit before
            // making a new code — no copy/paste round trip.
            // Structured types refill field-by-field through
            // the history recreate flow instead.
            val editableText =
                com.tuxunqr.android.qr.EditAsTextLogic.editableText(content)
            if (editableText != null) {
                tiles += Triple(Icons.Filled.Edit, "改一改再做一個") {
                    onEditAsText(editableText)
                }
            }
            // Recreate the same code from the raw payload, so the
            // user can show or forward the very code they scanned.
            tiles += Triple(
                Icons.Filled.QrCode,
                if (showRecreate) "收起同款碼" else "生成同款碼"
            ) {
                    if (showRecreate) {
                        showRecreate = false
                    } else {
                        when (
                            val plan = com.tuxunqr.android.qr.RecreateCodeLogic.plan(
                                format
                                    ?: (content as? ScanContent.PlainText)?.format,
                                content.raw
                            )
                        ) {
                            is com.tuxunqr.android.qr.RecreateCodeLogic.Plan.Blocked ->
                                scope.launch { snackbar.showSnackbar(plan.reason) }
                            is com.tuxunqr.android.qr.RecreateCodeLogic.Plan.Render ->
                                scope.launch {
                                    val bmp = kotlinx.coroutines.withContext(
                                        kotlinx.coroutines.Dispatchers.IO
                                    ) {
                                        com.tuxunqr.android.util.CodeRender.render(
                                            content.raw, plan.format,
                                            heightTier = barcodeHeight
                                        )
                                    }
                                    if (bmp == null) {
                                        snackbar.showSnackbar(
                                            "這個條碼的內容沒法原樣重新生成"
                                        )
                                    } else {
                                        recreateBitmap = bmp
                                        recreateWide = plan.wide
                                        recreateFormat = plan.format
                                        showRecreate = true
                                    }
                                }
                        }
                    }
                }
            tiles += Triple(Icons.Filled.Download, "存成圖片卡") {
                    scope.launch {
                        val bitmap = kotlinx.coroutines.withContext(
                            kotlinx.coroutines.Dispatchers.IO
                        ) {
                            com.tuxunqr.android.util.ResultCardRenderer.render(
                                com.tuxunqr.android.qr.ResultCardLogic.build(
                                    content, format, System.currentTimeMillis(),
                                    entryNote = note ?: ""
                                )
                            )
                        }
                        if (bitmap == null) {
                            com.tuxunqr.android.util.Feedback.error(context)
                            snackbar.showSnackbar("圖片卡生成失敗，請再試一次")
                        } else {
                            val fileName = com.tuxunqr.android.util.FileNames
                                .codeImageFileName(System.currentTimeMillis())
                            when (
                                val result = Actions.saveBitmapToDownloads(
                                    context, bitmap, fileName
                                )
                            ) {
                                is Actions.SaveImageResult.Ok ->
                                    snackbar.showSnackbar("已保存到下載目錄：${result.fileName}")
                                is Actions.SaveImageResult.Failed -> {
                                    com.tuxunqr.android.util.Feedback
                                        .error(context)
                                    snackbar.showSnackbar(result.reason)
                                }
                            }
                        }
                    }
                }
            tiles += Triple(Icons.Filled.Image, "分享圖片卡") {
                    scope.launch {
                        val bitmap = kotlinx.coroutines.withContext(
                            kotlinx.coroutines.Dispatchers.IO
                        ) {
                            com.tuxunqr.android.util.ResultCardRenderer.render(
                                com.tuxunqr.android.qr.ResultCardLogic.build(
                                    content, format, System.currentTimeMillis(),
                                    entryNote = note ?: ""
                                )
                            )
                        }
                        if (bitmap == null) {
                            com.tuxunqr.android.util.Feedback.error(context)
                            snackbar.showSnackbar("圖片卡生成失敗，請再試一次")
                        } else if (!Actions.shareBitmap(context, bitmap)) {
                            com.tuxunqr.android.util.Feedback.error(context)
                            snackbar.showSnackbar("分享沒能打開，請再試一次")
                        }
                    }
                }
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tiles.forEach { (icon, label, action) ->
                    ActionTile(icon = icon, label = label, onClick = action)
                }
            }
            if (showRecreate && recreateBitmap != null) {
                Spacer(Modifier.height(12.dp))
                ZoomableCodeCard(bitmap = recreateBitmap, wide = recreateWide)
                if (com.tuxunqr.android.qr.ImageSizeLogic
                        .isOneDimensional(recreateFormat)
                ) {
                    BarcodeHeightRow(
                        tier = barcodeHeight,
                        onSelect = { tier ->
                            barcodeHeight = tier
                            val fmt = recreateFormat ?: return@BarcodeHeightRow
                            scope.launch {
                                val bmp = kotlinx.coroutines.withContext(
                                    kotlinx.coroutines.Dispatchers.IO
                                ) {
                                    com.tuxunqr.android.util.CodeRender.render(
                                        content.raw, fmt, heightTier = tier
                                    )
                                }
                                if (bmp != null) recreateBitmap = bmp
                            }
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val bmp = recreateBitmap
                                ?: return@FilledTonalButton
                            val fileName = com.tuxunqr.android.util.FileNames
                                .codeImageFileName(System.currentTimeMillis())
                            when (
                                val result = Actions.saveBitmapToDownloads(
                                    context,
                                    com.tuxunqr.android.util.CodeRender
                                        .exitBitmap(
                                            bmp,
                                            recreateFormat ?: "QR_CODE",
                                            com.tuxunqr.android.qr
                                                .ImageSizeLogic.DEFAULT_SIZE,
                                            barcodeHeight
                                        ),
                                    fileName
                                )
                            ) {
                                is Actions.SaveImageResult.Ok ->
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            "已保存到下載目錄：${result.fileName}"
                                        )
                                    }
                                is Actions.SaveImageResult.Failed ->
                                    scope.launch {
                                        com.tuxunqr.android.util.Feedback
                                            .error(context)
                                        snackbar.showSnackbar(result.reason)
                                    }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text("保存同款碼") }
                    FilledTonalButton(
                        onClick = {
                            val bmp = recreateBitmap
                                ?: return@FilledTonalButton
                            if (!Actions.shareBitmap(
                                    context,
                                    com.tuxunqr.android.util.CodeRender
                                        .exitBitmap(
                                            bmp,
                                            recreateFormat ?: "QR_CODE",
                                            com.tuxunqr.android.qr
                                                .ImageSizeLogic.DEFAULT_SIZE,
                                            barcodeHeight
                                        )
                                )
                            ) {
                                scope.launch {
                                    snackbar.showSnackbar("分享沒能打開，請再試一次")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text("分享同款碼") }
                }
                FilledTonalButton(
                    onClick = {
                        val bmp = recreateBitmap ?: return@FilledTonalButton
                        if (!com.tuxunqr.android.util.CodePrint.print(
                                context,
                                com.tuxunqr.android.util.CodeRender
                                    .exitBitmap(
                                        bmp,
                                        recreateFormat ?: "QR_CODE",
                                        com.tuxunqr.android.qr
                                            .ImageSizeLogic.DEFAULT_SIZE,
                                        barcodeHeight
                                    )
                            )
                        ) {
                            scope.launch {
                                snackbar.showSnackbar("打印沒能打開，請再試一次")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text("打印同款碼") }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (confirmHttpOpen && content is ScanContent.Url) {
            val host = com.tuxunqr.android.qr.UrlParts
                .parse(content.url)?.host ?: content.url
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { confirmHttpOpen = false },
                title = { Text("打開這個網址？") },
                text = {
                    Text(
                        "$host\n\n" +
                            "這是未加密連接（http），內容在傳輸途中可能被別人看到。"
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            confirmHttpOpen = false
                            if (!Actions.openUrl(context, content.url)) {
                                scope.launch {
                                    snackbar.showSnackbar("沒有能打開這個網址的 App")
                                }
                            }
                        }
                    ) { Text("照樣打開") }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { confirmHttpOpen = false }
                    ) { Text("取消") }
                }
            )
        }
    }
}

private fun formatTime(ms: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
        .format(java.util.Date(ms))

private fun formatDate(ms: Long): String =
    // All-day boundaries are UTC midnights; format in UTC so the
    // date shown is the date in the payload, not a local shift.
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        .format(java.util.Date(ms))

/** The raw payload card (plain text and URL results). */
@Composable
private fun RawTextCard(raw: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        // Long-press text selection (v1.0.171): any part of the
        // content can be selected and copied, alongside the
        // whole-content copy button below.
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                raw,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

@Composable
private fun InfoCard(lines: List<Pair<String, String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            lines.forEach { (label, value) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Field values are selectable too (v1.0.171),
                // same long-press selection as the raw card.
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        value.ifBlank { "（空）" },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun BigAction(label: String, onClick: () -> Unit) {
    val context = LocalContext.current
    Button(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        // min height, not fixed: large font scales the label up
        // instead of clipping it.
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

/** One secondary-action tile in the icon grid (v1.0.102): a
 *  tonal surface with the icon over a small centred label. The
 *  label wraps instead of squeezing — and since v1.0.182 it is
 *  not line-capped: the label is the tile's only name (the icon
 *  carries no description), so truncating it at a large system
 *  font scale would leave the action unnamed. The label set is
 *  closed and its longest member (打開系統 WiFi 設置) takes two
 *  lines at fontScale 1.0–1.5 in this width and about four at
 *  2.0; the tile's height is elastic (heightIn min), so the
 *  tile simply grows with the label. */
@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.width(80.dp).heightIn(min = 84.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * The password gate for an encrypted envelope (v1.0.107). Shown
 * instead of the whole result page until the content is unlocked;
 * a wrong password and a tampered payload look exactly alike
 * under AES-GCM, and the copy says so instead of guessing.
 */
@Composable
private fun UnlockPane(
    envelope: String,
    onBack: () -> Unit,
    onUnlocked: (String) -> Unit
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Scaffold(topBar = { BackTopBar("加密內容", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor =
                        MaterialTheme.colorScheme.primaryContainer
                ),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "這段內容加了密",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "任何掃碼 App 掃到它都只能看到一串密文，" +
                            "只有知道密碼的人能解開。密碼是這段" +
                            "內容自帶的門檻，加密格式本身是公開" +
                            "的——安全只靠密碼，不靠格式保密。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    failed = false
                },
                label = { Text("密碼") },
                singleLine = true,
                isError = failed,
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    androidx.compose.material3.TextButton(
                        onClick = { showPassword = !showPassword }
                    ) {
                        Text(if (showPassword) "隱藏" else "顯示")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (failed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "解不開：密碼不對，或者內容不完整、被改過" +
                        "——這兩種情況看起來一樣，沒法分辨。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val plain = com.tuxunqr.android.qr.SecretEnvelope
                        .decrypt(envelope, password)
                    if (plain != null) {
                        com.tuxunqr.android.util.Feedback
                            .lightTap(context)
                        onUnlocked(plain)
                    } else {
                        failed = true
                        com.tuxunqr.android.util.Feedback
                            .error(context)
                    }
                },
                enabled = password.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text("解開")
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "密碼不會被保存：關掉這個頁面，下次打開這條" +
                    "記錄還要再輸一次。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
