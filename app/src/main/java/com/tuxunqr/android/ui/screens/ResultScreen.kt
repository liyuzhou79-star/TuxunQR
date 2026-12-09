@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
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
import androidx.compose.ui.graphics.graphicsLayer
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
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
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
    val lang = LocalAppLanguage.current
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
            expressive = uiStyle == UiStyle.EXPRESSIVE,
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
                        tr("已解開：下面是明文，複製或分享出去就不再受密碼保護", lang)
                    )
                }
            }
        )
        return
    }
    val content: ScanContent = unlockedContent ?: content

    val typeLabel = when (content) {
        is ScanContent.Url -> tr("網址", lang)
        is ScanContent.Wifi -> "WiFi"
        is ScanContent.Contact -> tr("名片", lang)
        is ScanContent.Phone -> tr("電話", lang)
        is ScanContent.Email -> tr("郵箱", lang)
        is ScanContent.Sms -> tr("短信", lang)
        is ScanContent.Geo -> tr("位置", lang)
        is ScanContent.CalendarEvent -> tr("日曆事件", lang)
        is ScanContent.PlainText -> tr("文字", lang)
        is ScanContent.Encrypted -> tr("加密內容", lang)
        is ScanContent.LoginAuth -> tr("登錄授權碼 · %s", lang).format(tr(content.platform, lang))
    }
    // The real symbology that was scanned (QR, Data Matrix, PDF417,
    // ...), shown in human words — never a hardcoded "QR_CODE".
    val formatLabel = tr(
        com.tuxunqr.android.qr.FormatNames.displayName(
            format ?: (content as? ScanContent.PlainText)?.format
        ),
        lang
    )
    // Product barcodes also get a GS1 registration-place line
    // (v1.0.36): where the barcode number was issued — not where
    // the product was made. Null for everything else.
    val effectiveFormat = format ?: (content as? ScanContent.PlainText)?.format
    val gs1Place = com.tuxunqr.android.qr.Gs1Prefix.registrationPlace(
        effectiveFormat, content.raw, lang
    )
    val gs1Special = if (gs1Place == null) {
        com.tuxunqr.android.qr.Gs1Prefix.specialKind(effectiveFormat, content.raw, lang)
    } else {
        null
    }
    // Check-digit verdict for product barcodes (v1.0.76): an
    // independent GS1 recomputation shown next to the GS1
    // lines — see Gs1CheckDigit for the honest basis (the
    // decoder already enforces the same check).
    val gs1Check = com.tuxunqr.android.qr.Gs1CheckDigit.cardValue(
        effectiveFormat, content.raw, lang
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
                            tr("沒有裝支付寶，或這個版本不支持這樣打開", lang)
                        com.tuxunqr.android.qr.PaymentCodeLogic
                            .Kind.WECHAT -> tr("沒有裝微信", lang)
                        com.tuxunqr.android.qr.PaymentCodeLogic
                            .Kind.UNIONPAY -> tr("沒有裝雲閃付", lang)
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

    @Composable
    fun ClassicResultLayout() {
        Scaffold(
            topBar = { BackTopBar(tr("掃描結果", lang), onBack) },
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
                                    tr("這是", lang) + com.tuxunqr.android.qr
                                        .PaymentCodeLogic
                                        .kindLabel(paymentKind, lang),
                                    style = MaterialTheme.typography
                                        .titleMedium
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                when {
                                    isAlipay ->
                                        tr("用支付寶付款會直接跳到這個碼的", lang) +
                                            tr("付款頁；沒有裝支付寶會如實", lang) +
                                            tr("告訴你。", lang)
                                    isWechat ->
                                        tr("微信沒有開放直達付款的入口，", lang) +
                                            tr("只能幫你打開微信，付款請在", lang) +
                                            tr("微信裡對著這個碼完成。", lang)
                                    else ->
                                        tr("點按鈕打開雲閃付付款；沒有裝", lang) +
                                            tr("雲閃付會如實告訴你。", lang)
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
                                        isAlipay -> tr("用支付寶付款", lang)
                                        isWechat -> tr("打開微信", lang)
                                        else -> tr("打開雲閃付", lang)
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
                                        tr("這是藥品追溯碼", lang)
                                    is com.tuxunqr.android.qr
                                        .MedicalCodeLogic.Hit.Udi ->
                                        tr("這是醫療器械 UDI（GS1）", lang)
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (medicalHit is com.tuxunqr.android.qr
                                    .MedicalCodeLogic.Hit.Udi
                            ) {
                                val fields = medicalHit.fields
                                Spacer(Modifier.height(10.dp))
                                listOfNotNull(
                                    tr("產品編號（GTIN）", lang) to fields.gtin,
                                    fields.lot?.let { tr("批號", lang) to it },
                                    fields.serial?.let { tr("序列號", lang) to it },
                                    com.tuxunqr.android.qr.MedicalCodeLogic
                                        .gs1DateDisplay(fields.expiry)
                                        ?.let { tr("有效期", lang) to it },
                                    com.tuxunqr.android.qr.MedicalCodeLogic
                                        .gs1DateDisplay(fields.productionDate)
                                        ?.let { tr("生產日期", lang) to it }
                                ).forEach { (label, value) ->
                                    Text(
                                        label,
                                        style = MaterialTheme.typography
                                            .labelLarge,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                    )
                                    // Field values are selectable too
                                    // (v1.0.225), same long-press
                                    // selection as InfoCard values (.171).
                                    androidx.compose.foundation.text.selection.SelectionContainer {
                                        Text(
                                            value,
                                            style = MaterialTheme.typography
                                                .bodyLarge
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                when (medicalHit) {
                                    is com.tuxunqr.android.qr
                                        .MedicalCodeLogic.Hit.DrugTrace ->
                                        tr("這是印在藥品包裝上的追溯碼（電子監管碼），", lang) +
                                            tr("一盒一碼。本 App 只能辨識格式，查不了", lang) +
                                            tr("真偽和流向；要查請用「碼上放心」等官方渠道。", lang)
                                    is com.tuxunqr.android.qr
                                        .MedicalCodeLogic.Hit.Udi ->
                                        tr("這是按 GS1 標準編的唯一標識，醫療器械的 ", lang) +
                                            tr("UDI 和部分藥品追溯碼都用這個格式。", lang) +
                                            tr("本 App 只拆解字段，不聯網核驗。", lang)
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
                            gs1Place?.let { tr("條碼註冊地", lang) to it },
                            gs1Special?.let { tr("條碼種類", lang) to it },
                            gs1Check?.let { tr("校驗位", lang) to it }
                        )
                    )
                    Spacer(Modifier.height(16.dp))
                }

                when (content) {
                    is ScanContent.Wifi -> {
                        InfoCard(
                            lines = listOf(
                                tr("名稱", lang) to content.ssid,
                                tr("密碼", lang) to (content.password ?: tr("（無密碼）", lang)),
                                tr("加密", lang) to content.security
                            )
                        )
                    }
                    is ScanContent.Contact -> {
                        InfoCard(
                            lines = buildList {
                                add(tr("姓名", lang) to content.name)
                                content.phones.forEach { add(tr("電話", lang) to it) }
                                content.emails.forEach { add(tr("郵箱", lang) to it) }
                                content.org?.takeIf { it.isNotBlank() }?.let { add(tr("公司", lang) to it) }
                                content.address?.takeIf { it.isNotBlank() }?.let { add(tr("地址", lang) to it) }
                                content.url?.takeIf { it.isNotBlank() }?.let { add(tr("網址", lang) to it) }
                                content.note?.takeIf { it.isNotBlank() }?.let { add(tr("備註", lang) to it) }
                            }
                        )
                    }
                    is ScanContent.Phone -> {
                        InfoCard(lines = listOf(tr("號碼", lang) to content.number))
                    }
                    is ScanContent.Email -> {
                        InfoCard(
                            lines = buildList {
                                add(tr("郵箱", lang) to content.address)
                                content.subject?.takeIf { it.isNotBlank() }?.let { add(tr("主題", lang) to it) }
                                content.body?.takeIf { it.isNotBlank() }?.let { add(tr("正文", lang) to it) }
                            }
                        )
                    }
                    is ScanContent.Sms -> {
                        InfoCard(
                            lines = buildList {
                                add(tr("號碼", lang) to content.number)
                                content.body?.takeIf { it.isNotBlank() }?.let { add(tr("內容", lang) to it) }
                            }
                        )
                    }
                    is ScanContent.Geo -> {
                        InfoCard(
                            lines = buildList {
                                add(tr("緯度", lang) to content.latitude.toString())
                                add(tr("經度", lang) to content.longitude.toString())
                                content.query?.takeIf { it.isNotBlank() }?.let { add(tr("地點", lang) to it) }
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
                                add(tr("標題", lang) to content.title)
                                if (insertFields.allDay) {
                                    add(tr("時間", lang) to tr("全天", lang))
                                    insertFields.beginMs?.let {
                                        add(tr("開始日期", lang) to formatDate(it))
                                    }
                                    com.tuxunqr.android.qr.CalendarInsertLogic
                                        .lastDayMs(insertFields)?.let {
                                            add(tr("結束日期", lang) to formatDate(it))
                                        }
                                } else {
                                    content.beginMs?.let { add(tr("開始", lang) to formatTime(it)) }
                                    content.endMs?.let { add(tr("結束", lang) to formatTime(it)) }
                                }
                                content.location?.takeIf { it.isNotBlank() }?.let { add(tr("地點", lang) to it) }
                                content.description?.takeIf { it.isNotBlank() }
                                    ?.let { add(tr("備註", lang) to it) }
                            }
                        )
                    }
                    is ScanContent.Url -> {
                        RawTextCard(content.raw)
                        // Scheme + host breakdown (v1.0.78), from the
                        // single UrlParts implementation; an
                        // unparseable URL keeps just the raw card.
                        val urlLines =
                            com.tuxunqr.android.qr.UrlParts.cardLines(content.url, lang)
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
                    .displayLines(effectiveFormat, metadata, lang)
                if (scanInfoLines.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(tr("掃描資訊", lang), style = MaterialTheme.typography.titleMedium)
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
                        Text(tr("分行複製", lang), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr("點一行就複製那一行", lang),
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
                                            snackbar.showSnackbar(tr("已複製第 %s 行", lang).format(line.number))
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
                                            tr("第 %s 行", lang).format(line.number),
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
                                    tr("還有 %s 行沒有列出，整段複製可以一次複製全部", lang).format(overflow),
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
                                tr("這條記錄", lang),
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
                                                if (now) tr("已置頂", lang) else tr("已取消置頂", lang)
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
                                                    tr("備註已清除", lang)
                                                } else {
                                                    tr("備註已保存", lang)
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
                    is ScanContent.Url -> BigAction(tr("打開網址", lang)) {
                        if (com.tuxunqr.android.qr.UrlParts
                                .isUnencryptedHttp(content.url)
                        ) {
                            confirmHttpOpen = true
                        } else if (!Actions.openUrl(context, content.url)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有能打開這個網址的 App", lang)) }
                        }
                    }
                    is ScanContent.Wifi -> BigAction(tr("連接這個 WiFi", lang)) {
                        Actions.connectWifi(context, content) { ok ->
                            scope.launch {
                                if (ok) {
                                    snackbar.showSnackbar(tr("已連接 %s", lang).format(content.ssid))
                                } else {
                                    snackbar.showSnackbar(tr("系統沒能連上，可以複製密碼後到系統設置裡手動連接", lang))
                                }
                            }
                        }
                    }
                    is ScanContent.Contact -> BigAction(tr("存到聯繫人", lang)) {
                        if (!Actions.saveContact(context, content)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有找到聯繫人 App", lang)) }
                        }
                    }
                    is ScanContent.Phone -> BigAction(tr("撥打電話", lang)) {
                        if (!Actions.dial(context, content.number)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有能撥號的 App", lang)) }
                        }
                    }
                    is ScanContent.Email -> BigAction(tr("寫郵件", lang)) {
                        if (!Actions.sendEmail(context, content)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有找到郵件 App", lang)) }
                        }
                    }
                    is ScanContent.Sms -> BigAction(tr("發短信", lang)) {
                        if (!Actions.sendSms(context, content)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有找到短信 App", lang)) }
                        }
                    }
                    is ScanContent.Geo -> BigAction(tr("在地圖打開", lang)) {
                        if (!Actions.openGeo(context, content)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有找到地圖 App", lang)) }
                        }
                    }
                    is ScanContent.CalendarEvent -> BigAction(tr("加入日曆", lang)) {
                        if (!Actions.addCalendarEvent(context, content)) {
                            scope.launch { snackbar.showSnackbar(tr("沒有找到日曆 App", lang)) }
                        }
                    }
                    is ScanContent.Encrypted -> BigAction(tr("已加密", lang)) { }
                    // Never rendered: login-authorisation content is
                    // intercepted by the app dispatch (v1.0.121) and
                    // gets its own explain page instead of this one.
                    is ScanContent.LoginAuth -> BigAction(tr("登錄授權碼", lang)) { }
                    is ScanContent.PlainText -> BigAction(tr("複製", lang)) {
                        Actions.copyText(
                            context, content.raw,
                            com.tuxunqr.android.qr.ClipboardLogic
                                .isSensitive(content)
                        )
                        scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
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
                tiles += Triple(Icons.Filled.QrCodeScanner, tr("再掃一個", lang)) {
                    onScanAgain()
                }
                // A bare phone number or email address can also be
                // saved as a contact (a business card already has
                // that as its primary action). ContactSaveLogic
                // decides which types offer it.
                val contactPrefill =
                    com.tuxunqr.android.qr.ContactSaveLogic.prefillFor(content)
                if (contactPrefill != null) {
                    tiles += Triple(Icons.Filled.PersonAdd, tr("存為聯繫人", lang)) {
                        if (!Actions.saveContactPrefill(context, contactPrefill)) {
                            scope.launch {
                                snackbar.showSnackbar(tr("沒有找到聯繫人 App", lang))
                            }
                        }
                    }
                }
                if (content is ScanContent.Wifi) {
                    // Copy-password only exists when there is a
                    // password: on an open network it would copy an
                    // empty string and still claim success.
                    content.password?.takeIf { it.isNotBlank() }?.let { password ->
                        tiles += Triple(Icons.Filled.Key, tr("複製密碼", lang)) {
                            Actions.copyText(context, password, sensitive = true)
                            scope.launch { snackbar.showSnackbar(tr("密碼已複製", lang)) }
                        }
                    }
                    tiles += Triple(Icons.Filled.Settings, tr("打開系統 WiFi 設置", lang)) {
                        Actions.openWifiSettings(context)
                    }
                }
                if (content !is ScanContent.PlainText) {
                    // Copy-all copies the same human-readable text
                    // the Share button below sends (ShareTextLogic,
                    // the one assembly), not the raw machine payload
                    // (v1.0.94). URLs pass through textFor verbatim,
                    // so they still copy the raw address as before.
                    tiles += Triple(Icons.Filled.ContentCopy, tr("複製全部", lang)) {
                        Actions.copyText(
                            context,
                            com.tuxunqr.android.qr.ShareTextLogic.textFor(
                                content, format, note ?: "", lang
                            ),
                            com.tuxunqr.android.qr.ClipboardLogic
                                .isSensitive(content)
                        )
                        scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                    }
                }
                tiles += Triple(Icons.Filled.Share, tr("分享", lang)) {
                    // Structured results share human-readable lines
                    // (ShareTextLogic, same fields as the card image);
                    // text/URL keep sharing the raw payload verbatim.
                    Actions.shareText(
                        context,
                        com.tuxunqr.android.qr.ShareTextLogic.textFor(
                            content, format, note ?: "", lang
                        )
                    , lang)
                }
                // Plain text / URL results can be carried into the
                // create page's text form for a quick edit before
                // making a new code — no copy/paste round trip.
                // Structured types refill field-by-field through
                // the history recreate flow instead.
                val editableText =
                    com.tuxunqr.android.qr.EditAsTextLogic.editableText(content)
                if (editableText != null) {
                    tiles += Triple(Icons.Filled.Edit, tr("改一改再做一個", lang)) {
                        onEditAsText(editableText)
                    }
                }
                // Recreate the same code from the raw payload, so the
                // user can show or forward the very code they scanned.
                tiles += Triple(
                    Icons.Filled.QrCode,
                    if (showRecreate) tr("收起同款碼", lang) else tr("生成同款碼", lang)
                ) {
                        if (showRecreate) {
                            showRecreate = false
                        } else {
                            when (
                                val plan = com.tuxunqr.android.qr.RecreateCodeLogic.plan(
                                    format
                                        ?: (content as? ScanContent.PlainText)?.format,
                                    content.raw
                                , lang)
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
                                                tr("這個條碼的內容沒法原樣重新生成", lang)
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
                tiles += Triple(Icons.Filled.Download, tr("存成圖片卡", lang)) {
                        scope.launch {
                            val bitmap = kotlinx.coroutines.withContext(
                                kotlinx.coroutines.Dispatchers.IO
                            ) {
                                com.tuxunqr.android.util.ResultCardRenderer.render(
                                    com.tuxunqr.android.qr.ResultCardLogic.build(
                                        content, format, System.currentTimeMillis(),
                                        entryNote = note ?: "",
                                        language = lang
                                    )
                                , lang)
                            }
                            if (bitmap == null) {
                                com.tuxunqr.android.util.Feedback.error(context)
                                snackbar.showSnackbar(tr("圖片卡生成失敗，請再試一次", lang))
                            } else {
                                val fileName = com.tuxunqr.android.util.FileNames
                                    .codeImageFileName(System.currentTimeMillis())
                                when (
                                    val result = Actions.saveBitmapToDownloads(
                                        context, bitmap, fileName
                                    , lang)
                                ) {
                                    is Actions.SaveImageResult.Ok ->
                                        snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                    is Actions.SaveImageResult.Failed -> {
                                        com.tuxunqr.android.util.Feedback
                                            .error(context)
                                        snackbar.showSnackbar(result.reason)
                                    }
                                }
                            }
                        }
                    }
                tiles += Triple(Icons.Filled.Image, tr("分享圖片卡", lang)) {
                        scope.launch {
                            val bitmap = kotlinx.coroutines.withContext(
                                kotlinx.coroutines.Dispatchers.IO
                            ) {
                                com.tuxunqr.android.util.ResultCardRenderer.render(
                                    com.tuxunqr.android.qr.ResultCardLogic.build(
                                        content, format, System.currentTimeMillis(),
                                        entryNote = note ?: "",
                                        language = lang
                                    )
                                , lang)
                            }
                            if (bitmap == null) {
                                com.tuxunqr.android.util.Feedback.error(context)
                                snackbar.showSnackbar(tr("圖片卡生成失敗，請再試一次", lang))
                            } else if (!Actions.shareBitmap(context, bitmap, lang)) {
                                com.tuxunqr.android.util.Feedback.error(context)
                                snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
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
                                    , lang)
                                ) {
                                    is Actions.SaveImageResult.Ok ->
                                        scope.launch {
                                            snackbar.showSnackbar(
                                                tr("已保存到下載目錄：%s", lang).format(result.fileName)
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
                        ) { Text(tr("保存同款碼", lang)) }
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
                                    , lang)
                                ) {
                                    scope.launch {
                                        snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) { Text(tr("分享同款碼", lang)) }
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
                                , lang)
                            ) {
                                scope.launch {
                                    snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text(tr("打印同款碼", lang)) }
                }
                Spacer(Modifier.height(24.dp))
            }
            if (confirmHttpOpen && content is ScanContent.Url) {
                val host = com.tuxunqr.android.qr.UrlParts
                    .parse(content.url)?.host ?: content.url
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmHttpOpen = false },
                    title = { Text(tr("打開這個網址？", lang)) },
                    text = {
                        Text(
                            "$host\n\n" +
                                tr("這是未加密連接（http），內容在傳輸途中可能被別人看到。", lang)
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                confirmHttpOpen = false
                                if (!Actions.openUrl(context, content.url)) {
                                    scope.launch {
                                        snackbar.showSnackbar(tr("沒有能打開這個網址的 App", lang))
                                    }
                                }
                            }
                        ) { Text(tr("照樣打開", lang)) }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { confirmHttpOpen = false }
                        ) { Text(tr("取消", lang)) }
                    }
                )
            }
        }
    }

    @Composable
    fun ExpressiveResultLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(
                topBar = { BackTopBar(tr("掃描結果", lang), onBack, expressive = true) },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    ExpressiveResultEnter(0) {
                    Column {
                        Text(
                            typeLabel,
                            style = MaterialTheme.typography.titleLargeEmphasized
                        )
                        Spacer(Modifier.height(4.dp))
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
                    }
                    }
                    Spacer(Modifier.height(16.dp))

                    // Payment collection codes get a banner of their own
                    // (v1.0.104): what it is, what the button will do, and
                    // an honest failure message when the app is missing.
                    if (paymentKind != null) {
                        val isAlipay = paymentKind ==
                            com.tuxunqr.android.qr.PaymentCodeLogic.Kind.ALIPAY
                        val isWechat = paymentKind ==
                            com.tuxunqr.android.qr.PaymentCodeLogic.Kind.WECHAT
                        ExpressiveResultEnter(1) {
                        Card(
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.primaryContainer
                                ),
                                shape = MaterialTheme.shapes.extraLarge,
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
                                            tr("這是", lang) + com.tuxunqr.android.qr
                                                .PaymentCodeLogic
                                                .kindLabel(paymentKind, lang),
                                            style = MaterialTheme.typography
                                                .titleMediumEmphasized
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        when {
                                            isAlipay ->
                                                tr("用支付寶付款會直接跳到這個碼的", lang) +
                                                    tr("付款頁；沒有裝支付寶會如實", lang) +
                                                    tr("告訴你。", lang)
                                            isWechat ->
                                                tr("微信沒有開放直達付款的入口，", lang) +
                                                    tr("只能幫你打開微信，付款請在", lang) +
                                                    tr("微信裡對著這個碼完成。", lang)
                                            else ->
                                                tr("點按鈕打開雲閃付付款；沒有裝", lang) +
                                                    tr("雲閃付會如實告訴你。", lang)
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
                                        modifier = Modifier.fillMaxWidth(),
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(
                                            when {
                                                isAlipay -> tr("用支付寶付款", lang)
                                                isWechat -> tr("打開微信", lang)
                                                else -> tr("打開雲閃付", lang)
                                            }
                                        )
                                    }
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
                        ExpressiveResultEnter(2) {
                        Card(
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                shape = MaterialTheme.shapes.extraLarge,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(20.dp)) {
                                    Text(
                                        when (medicalHit) {
                                            is com.tuxunqr.android.qr
                                                .MedicalCodeLogic.Hit.DrugTrace ->
                                                tr("這是藥品追溯碼", lang)
                                            is com.tuxunqr.android.qr
                                                .MedicalCodeLogic.Hit.Udi ->
                                                tr("這是醫療器械 UDI（GS1）", lang)
                                        },
                                        style = MaterialTheme.typography.titleMediumEmphasized
                                    )
                                    if (medicalHit is com.tuxunqr.android.qr
                                            .MedicalCodeLogic.Hit.Udi
                                    ) {
                                        val fields = medicalHit.fields
                                        Spacer(Modifier.height(10.dp))
                                        listOfNotNull(
                                            tr("產品編號（GTIN）", lang) to fields.gtin,
                                            fields.lot?.let { tr("批號", lang) to it },
                                            fields.serial?.let { tr("序列號", lang) to it },
                                            com.tuxunqr.android.qr.MedicalCodeLogic
                                                .gs1DateDisplay(fields.expiry)
                                                ?.let { tr("有效期", lang) to it },
                                            com.tuxunqr.android.qr.MedicalCodeLogic
                                                .gs1DateDisplay(fields.productionDate)
                                                ?.let { tr("生產日期", lang) to it }
                                        ).forEach { (label, value) ->
                                            Text(
                                                label,
                                                style = MaterialTheme.typography
                                                    .labelLarge,
                                                color = MaterialTheme.colorScheme
                                                    .onSurfaceVariant
                                            )
                                            // Field values are selectable too
                                            // (v1.0.225), same long-press
                                            // selection as InfoCard values (.171).
                                            androidx.compose.foundation.text.selection.SelectionContainer {
                                                Text(
                                                    value,
                                                    style = MaterialTheme.typography
                                                        .bodyLarge
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        when (medicalHit) {
                                            is com.tuxunqr.android.qr
                                                .MedicalCodeLogic.Hit.DrugTrace ->
                                                tr("這是印在藥品包裝上的追溯碼（電子監管碼），", lang) +
                                                    tr("一盒一碼。本 App 只能辨識格式，查不了", lang) +
                                                    tr("真偽和流向；要查請用「碼上放心」等官方渠道。", lang)
                                            is com.tuxunqr.android.qr
                                                .MedicalCodeLogic.Hit.Udi ->
                                                tr("這是按 GS1 標準編的唯一標識，醫療器械的 ", lang) +
                                                    tr("UDI 和部分藥品追溯碼都用這個格式。", lang) +
                                                    tr("本 App 只拆解字段，不聯網核驗。", lang)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    // Content group (v1.0.315): the GS1 card and the
                    // content card read as one group under the reused
                    // "內容" title (4dp to the first card, 4dp seam
                    // between the two cards); the title sits outside
                    // the stagger blocks, like the scan-info and
                    // line-copy titles below.
                    Text(
                        tr("內容", lang),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    if (gs1Place != null || gs1Special != null || gs1Check != null) {
                        ExpressiveResultEnter(3) {
                        InfoCard(expressive = true,
                                lines = listOfNotNull(
                                    gs1Place?.let { tr("條碼註冊地", lang) to it },
                                    gs1Special?.let { tr("條碼種類", lang) to it },
                                    gs1Check?.let { tr("校驗位", lang) to it }
                                )
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    ExpressiveResultEnter(4) {
                    when (content) {
                            is ScanContent.Wifi -> {
                                InfoCard(expressive = true,
                                    lines = listOf(
                                        tr("名稱", lang) to content.ssid,
                                        tr("密碼", lang) to (content.password ?: tr("（無密碼）", lang)),
                                        tr("加密", lang) to content.security
                                    )
                                )
                            }
                            is ScanContent.Contact -> {
                                InfoCard(expressive = true,
                                    lines = buildList {
                                        add(tr("姓名", lang) to content.name)
                                        content.phones.forEach { add(tr("電話", lang) to it) }
                                        content.emails.forEach { add(tr("郵箱", lang) to it) }
                                        content.org?.takeIf { it.isNotBlank() }?.let { add(tr("公司", lang) to it) }
                                        content.address?.takeIf { it.isNotBlank() }?.let { add(tr("地址", lang) to it) }
                                        content.url?.takeIf { it.isNotBlank() }?.let { add(tr("網址", lang) to it) }
                                        content.note?.takeIf { it.isNotBlank() }?.let { add(tr("備註", lang) to it) }
                                    }
                                )
                            }
                            is ScanContent.Phone -> {
                                InfoCard(expressive = true, lines = listOf(tr("號碼", lang) to content.number))
                            }
                            is ScanContent.Email -> {
                                InfoCard(expressive = true,
                                    lines = buildList {
                                        add(tr("郵箱", lang) to content.address)
                                        content.subject?.takeIf { it.isNotBlank() }?.let { add(tr("主題", lang) to it) }
                                        content.body?.takeIf { it.isNotBlank() }?.let { add(tr("正文", lang) to it) }
                                    }
                                )
                            }
                            is ScanContent.Sms -> {
                                InfoCard(expressive = true,
                                    lines = buildList {
                                        add(tr("號碼", lang) to content.number)
                                        content.body?.takeIf { it.isNotBlank() }?.let { add(tr("內容", lang) to it) }
                                    }
                                )
                            }
                            is ScanContent.Geo -> {
                                InfoCard(expressive = true,
                                    lines = buildList {
                                        add(tr("緯度", lang) to content.latitude.toString())
                                        add(tr("經度", lang) to content.longitude.toString())
                                        content.query?.takeIf { it.isNotBlank() }?.let { add(tr("地點", lang) to it) }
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
                                InfoCard(expressive = true,
                                    lines = buildList {
                                        add(tr("標題", lang) to content.title)
                                        if (insertFields.allDay) {
                                            add(tr("時間", lang) to tr("全天", lang))
                                            insertFields.beginMs?.let {
                                                add(tr("開始日期", lang) to formatDate(it))
                                            }
                                            com.tuxunqr.android.qr.CalendarInsertLogic
                                                .lastDayMs(insertFields)?.let {
                                                    add(tr("結束日期", lang) to formatDate(it))
                                                }
                                        } else {
                                            content.beginMs?.let { add(tr("開始", lang) to formatTime(it)) }
                                            content.endMs?.let { add(tr("結束", lang) to formatTime(it)) }
                                        }
                                        content.location?.takeIf { it.isNotBlank() }?.let { add(tr("地點", lang) to it) }
                                        content.description?.takeIf { it.isNotBlank() }
                                            ?.let { add(tr("備註", lang) to it) }
                                    }
                                )
                            }
                            is ScanContent.Url -> {
                                // Scheme + host breakdown (v1.0.78), from the
                                // single UrlParts implementation; an
                                // unparseable URL keeps just the raw card.
                                // v1.0.287: the raw card and the breakdown
                                // card are two children of this Enter
                                // block's Box — without this Column the
                                // later card covers the earlier one.
                                val urlLines =
                                    com.tuxunqr.android.qr.UrlParts.cardLines(content.url, lang)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    RawTextCard(content.raw, expressive = true)
                                    if (urlLines != null) {
                                        InfoCard(expressive = true, lines = urlLines)
                                    }
                                }
                            }
                            else -> {
                                RawTextCard(content.raw, expressive = true)
                            }
                        }
                    }

                    // Scan info (v1.0.85): what the decoder itself
                    // reported about this decode — error-correction
                    // level, supplement digits, repairs it had to make.
                    // Only fresh decodes carry metadata; a result
                    // reopened from history has none and the whole
                    // section stays out, like it was never there.
                    val scanInfoLines = com.tuxunqr.android.qr.ScanInfoLogic
                        .displayLines(effectiveFormat, metadata, lang)
                    if (scanInfoLines.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(tr("掃描資訊", lang), style = MaterialTheme.typography.titleMediumEmphasized)
                        Spacer(Modifier.height(4.dp))
                        ExpressiveResultEnter(5) {
                        InfoCard(expressive = true, lines = scanInfoLines)
                        }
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
                            Spacer(Modifier.height(16.dp))
                            Text(tr("分行複製", lang), style = MaterialTheme.typography.titleMediumEmphasized)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr("點一行就複製那一行", lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            ExpressiveResultEnter(6) {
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
                                                    snackbar.showSnackbar(tr("已複製第 %s 行", lang).format(line.number))
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = MaterialTheme.shapes.extraLarge,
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
                                                    tr("第 %s 行", lang).format(line.number),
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
                                            tr("還有 %s 行沒有列出，整段複製可以一次複製全部", lang).format(overflow),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
                        Spacer(Modifier.height(16.dp))
                        ExpressiveResultEnter(7) {
                        Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column {
                                    Text(
                                        tr("這條記錄", lang),
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            start = 16.dp, top = 16.dp, end = 16.dp
                                        )
                                    )
                                    if (pinned != null) {
                                        com.tuxunqr.android.ui.components.PinSection(
                                            pinned = pinned,
                                            bare = true,
                                            expressive = true,
                                            onToggle = { now ->
                                                onPinnedChange(now)
                                                scope.launch {
                                                    snackbar.showSnackbar(
                                                        if (now) tr("已置頂", lang) else tr("已取消置頂", lang)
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
                                            expressive = true,
                                            onSave = { saved ->
                                                onNoteChange(saved)
                                                scope.launch {
                                                    snackbar.showSnackbar(
                                                        if (saved.isBlank()) {
                                                            tr("備註已清除", lang)
                                                        } else {
                                                            tr("備註已保存", lang)
                                                        }
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Primary action per type
                    ExpressiveResultEnter(8) {
                    when (content) {
                            is ScanContent.Url -> BigAction(tr("打開網址", lang), expressive = true) {
                                if (com.tuxunqr.android.qr.UrlParts
                                        .isUnencryptedHttp(content.url)
                                ) {
                                    confirmHttpOpen = true
                                } else if (!Actions.openUrl(context, content.url)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有能打開這個網址的 App", lang)) }
                                }
                            }
                            is ScanContent.Wifi -> BigAction(tr("連接這個 WiFi", lang), expressive = true) {
                                Actions.connectWifi(context, content) { ok ->
                                    scope.launch {
                                        if (ok) {
                                            snackbar.showSnackbar(tr("已連接 %s", lang).format(content.ssid))
                                        } else {
                                            snackbar.showSnackbar(tr("系統沒能連上，可以複製密碼後到系統設置裡手動連接", lang))
                                        }
                                    }
                                }
                            }
                            is ScanContent.Contact -> BigAction(tr("存到聯繫人", lang), expressive = true) {
                                if (!Actions.saveContact(context, content)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有找到聯繫人 App", lang)) }
                                }
                            }
                            is ScanContent.Phone -> BigAction(tr("撥打電話", lang), expressive = true) {
                                if (!Actions.dial(context, content.number)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有能撥號的 App", lang)) }
                                }
                            }
                            is ScanContent.Email -> BigAction(tr("寫郵件", lang), expressive = true) {
                                if (!Actions.sendEmail(context, content)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有找到郵件 App", lang)) }
                                }
                            }
                            is ScanContent.Sms -> BigAction(tr("發短信", lang), expressive = true) {
                                if (!Actions.sendSms(context, content)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有找到短信 App", lang)) }
                                }
                            }
                            is ScanContent.Geo -> BigAction(tr("在地圖打開", lang), expressive = true) {
                                if (!Actions.openGeo(context, content)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有找到地圖 App", lang)) }
                                }
                            }
                            is ScanContent.CalendarEvent -> BigAction(tr("加入日曆", lang), expressive = true) {
                                if (!Actions.addCalendarEvent(context, content)) {
                                    scope.launch { snackbar.showSnackbar(tr("沒有找到日曆 App", lang)) }
                                }
                            }
                            is ScanContent.Encrypted -> BigAction(tr("已加密", lang), expressive = true) { }
                            // Never rendered: login-authorisation content is
                            // intercepted by the app dispatch (v1.0.121) and
                            // gets its own explain page instead of this one.
                            is ScanContent.LoginAuth -> BigAction(tr("登錄授權碼", lang), expressive = true) { }
                            is ScanContent.PlainText -> BigAction(tr("複製", lang), expressive = true) {
                                Actions.copyText(
                                    context, content.raw,
                                    com.tuxunqr.android.qr.ClipboardLogic
                                        .isSensitive(content)
                                )
                                scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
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
                    tiles += Triple(Icons.Filled.QrCodeScanner, tr("再掃一個", lang)) {
                        onScanAgain()
                    }
                    // A bare phone number or email address can also be
                    // saved as a contact (a business card already has
                    // that as its primary action). ContactSaveLogic
                    // decides which types offer it.
                    val contactPrefill =
                        com.tuxunqr.android.qr.ContactSaveLogic.prefillFor(content)
                    if (contactPrefill != null) {
                        tiles += Triple(Icons.Filled.PersonAdd, tr("存為聯繫人", lang)) {
                            if (!Actions.saveContactPrefill(context, contactPrefill)) {
                                scope.launch {
                                    snackbar.showSnackbar(tr("沒有找到聯繫人 App", lang))
                                }
                            }
                        }
                    }
                    if (content is ScanContent.Wifi) {
                        // Copy-password only exists when there is a
                        // password: on an open network it would copy an
                        // empty string and still claim success.
                        content.password?.takeIf { it.isNotBlank() }?.let { password ->
                            tiles += Triple(Icons.Filled.Key, tr("複製密碼", lang)) {
                                Actions.copyText(context, password, sensitive = true)
                                scope.launch { snackbar.showSnackbar(tr("密碼已複製", lang)) }
                            }
                        }
                        tiles += Triple(Icons.Filled.Settings, tr("打開系統 WiFi 設置", lang)) {
                            Actions.openWifiSettings(context)
                        }
                    }
                    if (content !is ScanContent.PlainText) {
                        // Copy-all copies the same human-readable text
                        // the Share button below sends (ShareTextLogic,
                        // the one assembly), not the raw machine payload
                        // (v1.0.94). URLs pass through textFor verbatim,
                        // so they still copy the raw address as before.
                        tiles += Triple(Icons.Filled.ContentCopy, tr("複製全部", lang)) {
                            Actions.copyText(
                                context,
                                com.tuxunqr.android.qr.ShareTextLogic.textFor(
                                    content, format, note ?: "", lang
                                ),
                                com.tuxunqr.android.qr.ClipboardLogic
                                    .isSensitive(content)
                            )
                            scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                        }
                    }
                    tiles += Triple(Icons.Filled.Share, tr("分享", lang)) {
                        // Structured results share human-readable lines
                        // (ShareTextLogic, same fields as the card image);
                        // text/URL keep sharing the raw payload verbatim.
                        Actions.shareText(
                            context,
                            com.tuxunqr.android.qr.ShareTextLogic.textFor(
                                content, format, note ?: "", lang
                            )
                        , lang)
                    }
                    // Plain text / URL results can be carried into the
                    // create page's text form for a quick edit before
                    // making a new code — no copy/paste round trip.
                    // Structured types refill field-by-field through
                    // the history recreate flow instead.
                    val editableText =
                        com.tuxunqr.android.qr.EditAsTextLogic.editableText(content)
                    if (editableText != null) {
                        tiles += Triple(Icons.Filled.Edit, tr("改一改再做一個", lang)) {
                            onEditAsText(editableText)
                        }
                    }
                    // Recreate the same code from the raw payload, so the
                    // user can show or forward the very code they scanned.
                    tiles += Triple(
                        Icons.Filled.QrCode,
                        if (showRecreate) tr("收起同款碼", lang) else tr("生成同款碼", lang)
                    ) {
                            if (showRecreate) {
                                showRecreate = false
                            } else {
                                when (
                                    val plan = com.tuxunqr.android.qr.RecreateCodeLogic.plan(
                                        format
                                            ?: (content as? ScanContent.PlainText)?.format,
                                        content.raw
                                    , lang)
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
                                                    tr("這個條碼的內容沒法原樣重新生成", lang)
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
                    tiles += Triple(Icons.Filled.Download, tr("存成圖片卡", lang)) {
                            scope.launch {
                                val bitmap = kotlinx.coroutines.withContext(
                                    kotlinx.coroutines.Dispatchers.IO
                                ) {
                                    com.tuxunqr.android.util.ResultCardRenderer.render(
                                        com.tuxunqr.android.qr.ResultCardLogic.build(
                                            content, format, System.currentTimeMillis(),
                                            entryNote = note ?: "",
                                            language = lang
                                        )
                                    , lang)
                                }
                                if (bitmap == null) {
                                    com.tuxunqr.android.util.Feedback.error(context)
                                    snackbar.showSnackbar(tr("圖片卡生成失敗，請再試一次", lang))
                                } else {
                                    val fileName = com.tuxunqr.android.util.FileNames
                                        .codeImageFileName(System.currentTimeMillis())
                                    when (
                                        val result = Actions.saveBitmapToDownloads(
                                            context, bitmap, fileName
                                        , lang)
                                    ) {
                                        is Actions.SaveImageResult.Ok ->
                                            snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                        is Actions.SaveImageResult.Failed -> {
                                            com.tuxunqr.android.util.Feedback
                                                .error(context)
                                            snackbar.showSnackbar(result.reason)
                                        }
                                    }
                                }
                            }
                        }
                    tiles += Triple(Icons.Filled.Image, tr("分享圖片卡", lang)) {
                            scope.launch {
                                val bitmap = kotlinx.coroutines.withContext(
                                    kotlinx.coroutines.Dispatchers.IO
                                ) {
                                    com.tuxunqr.android.util.ResultCardRenderer.render(
                                        com.tuxunqr.android.qr.ResultCardLogic.build(
                                            content, format, System.currentTimeMillis(),
                                            entryNote = note ?: "",
                                            language = lang
                                        )
                                    , lang)
                                }
                                if (bitmap == null) {
                                    com.tuxunqr.android.util.Feedback.error(context)
                                    snackbar.showSnackbar(tr("圖片卡生成失敗，請再試一次", lang))
                                } else if (!Actions.shareBitmap(context, bitmap, lang)) {
                                    com.tuxunqr.android.util.Feedback.error(context)
                                    snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                }
                            }
                        }
                    ExpressiveResultEnter(9) {
                    androidx.compose.foundation.layout.FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tiles.forEach { (icon, label, action) ->
                                ActionTile(icon = icon, label = label, onClick = action, expressive = true)
                            }
                        }
                    }
                    ExpressiveResultEnter(10) {
                    if (showRecreate && recreateBitmap != null) {
                            // Recreated-code hero (v1.0.315): the doubled
                            // top gap is gone — the old first-child
                            // Spacer(12.dp) stacked with this Column's
                            // spacedBy(12.dp) for 24dp against the
                            // classic page's single 12dp. The leading
                            // 12dp is now one Spacer in a plain Column
                            // (no spacedBy to stack with), the section
                            // gains a small "生成同款碼" group title
                            // (4dp to the hero card), and the code sits
                            // in a hero card (surfaceContainerLow,
                            // extraLarge, 16dp padding) instead of
                            // floating bare in the column.
                            Column {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    tr("生成同款碼", lang),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.cardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        ZoomableCodeCard(bitmap = recreateBitmap, wide = recreateWide)
                                    }
                                }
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
                                                , lang)
                                            ) {
                                                is Actions.SaveImageResult.Ok ->
                                                    scope.launch {
                                                        snackbar.showSnackbar(
                                                            tr("已保存到下載目錄：%s", lang).format(result.fileName)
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
                                        shapes = ButtonDefaults.shapes()
                                    ) { Text(tr("保存同款碼", lang)) }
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
                                                , lang)
                                            ) {
                                                scope.launch {
                                                    snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                        shapes = ButtonDefaults.shapes()
                                    ) { Text(tr("分享同款碼", lang)) }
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
                                            , lang)
                                        ) {
                                            scope.launch {
                                                snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) { Text(tr("打印同款碼", lang)) }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                if (confirmHttpOpen && content is ScanContent.Url) {
                    val host = com.tuxunqr.android.qr.UrlParts
                        .parse(content.url)?.host ?: content.url
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { confirmHttpOpen = false },
                        shape = MaterialTheme.shapes.extraLarge,
                        title = { Text(tr("打開這個網址？", lang), style = MaterialTheme.typography.titleLargeEmphasized) },
                        text = {
                            Column {
                                Text(
                                    host,
                                    style = MaterialTheme.typography.bodyLargeEmphasized
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    tr("這是未加密連接（http），內容在傳輸途中可能被別人看到。", lang)
                                )
                            }
                        },
                        confirmButton = {
                            androidx.compose.material3.TextButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    confirmHttpOpen = false
                                    if (!Actions.openUrl(context, content.url)) {
                                        scope.launch {
                                            snackbar.showSnackbar(tr("沒有能打開這個網址的 App", lang))
                                        }
                                    }
                                }
                            ) { Text(tr("照樣打開", lang)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(
                                onClick = { confirmHttpOpen = false },
                                shapes = ButtonDefaults.shapes()
                            ) { Text(tr("取消", lang)) }
                        }
                    )
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveResultLayout()
    } else {
        ClassicResultLayout()
    }
}


/**
 * One staggered entrance block for the expressive result page
 * (reworked v1.0.279 for the collapse): same look as before —
 * fade in plus a short rise, 300ms, 60ms more delay per block,
 * runs once when the result page appears — but collapse-proof.
 * The old version drove the entrance through AnimatedVisibility
 * + MutableTransitionState, which folds to zero height after a
 * state change (.274 theme-page lesson, .275 fix). This version
 * lays the content out at full size always and only animates
 * drawing: an Animatable progress drives alpha and a
 * graphicsLayer rise, so even if the animation re-runs the layout
 * can only fade in again, never collapse. Same shape as the home
 * (.266) and scan (.267) pages.
 */
@Composable
private fun ExpressiveResultEnter(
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
private fun RawTextCard(raw: String, expressive: Boolean = false) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = if (expressive) MaterialTheme.shapes.extraLarge
        else MaterialTheme.shapes.large,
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
private fun InfoCard(lines: List<Pair<String, String>>, expressive: Boolean = false) {
    val lang = LocalAppLanguage.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = if (expressive) MaterialTheme.shapes.extraLarge
        else MaterialTheme.shapes.large,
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
                        value.ifBlank { tr("（空）", lang) },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun BigAction(label: String, expressive: Boolean = false, onClick: () -> Unit) {
    val context = LocalContext.current
    val click = {
        com.tuxunqr.android.util.Feedback.lightTap(context)
        onClick()
    }
    // Button has two overloads in material3 1.5.0 (shape vs
    // ButtonShapes, verified against the real jar): the expressive
    // layout takes the shapes overload, the classic one the shape.
    if (expressive) {
        Button(
            onClick = click,
            // min height, not fixed: large font scales the label up
            // instead of clipping it.
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 4.dp),
            shapes = ButtonDefaults.shapes()
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    } else {
        Button(
            onClick = click,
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
    onClick: () -> Unit,
    expressive: Boolean = false
) {
    val context = LocalContext.current
    Surface(
        onClick = {
            com.tuxunqr.android.util.Feedback.lightTap(context)
            onClick()
        },
        shape = if (expressive) MaterialTheme.shapes.extraLarge
        else MaterialTheme.shapes.large,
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
    onUnlocked: (String) -> Unit,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    Scaffold(topBar = { BackTopBar(tr("加密內容", lang), onBack, expressive = expressive) }) { padding ->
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
                shape = if (expressive) MaterialTheme.shapes.extraLarge
                else MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            tr("這段內容加了密", lang),
                            style = if (expressive) MaterialTheme.typography.titleMediumEmphasized else MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("任何掃碼 App 掃到它都只能看到一串密文，", lang) +
                            tr("只有知道密碼的人能解開。密碼是這段", lang) +
                            tr("內容自帶的門檻，加密格式本身是公開", lang) +
                            tr("的——安全只靠密碼，不靠格式保密。", lang),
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
                label = { Text(tr("密碼", lang)) },
                singleLine = true,
                isError = failed,
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    androidx.compose.material3.TextButton(
                        onClick = { showPassword = !showPassword },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(if (showPassword) tr("隱藏", lang) else tr("顯示", lang))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (failed) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("解不開：密碼不對，或者內容不完整、被改過", lang) +
                        tr("——這兩種情況看起來一樣，沒法分辨。", lang),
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
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(tr("解開", lang))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                tr("密碼不會被保存：關掉這個頁面，下次打開這條", lang) +
                    tr("記錄還要再輸一次。", lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
