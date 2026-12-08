@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.tr
import com.tuxunqr.android.data.UiStyle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.tuxunqr.android.R
import com.tuxunqr.android.qr.BarcodeLogic
import com.tuxunqr.android.qr.BarcodeValidation
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.QrBuilders
import com.tuxunqr.android.qr.QrCodec
import com.tuxunqr.android.ui.components.BackTopBar
import com.tuxunqr.android.ui.components.rememberPressScale
import com.tuxunqr.android.ui.components.themeSwatch
import com.tuxunqr.android.data.ThemeChoice
import com.tuxunqr.android.util.Actions
import com.tuxunqr.android.util.FileNames
import kotlinx.coroutines.launch

private enum class CreateType(val label: String) {
    TEXT("文字"),
    URL("網址"),
    WIFI("WiFi"),
    CONTACT("名片"),
    PHONE("電話"),
    EMAIL("郵箱"),
    SMS("短信"),
    LOCATION("位置"),
    BARCODE("條碼"),
    EVENT("日曆事件"),
    SECRET("加密文字");

    fun displayName(language: String): String = tr(label, language)
}

private val FG_CHOICES = listOf("THEME", "BLACK", "PURPLE", "PINK", "BLUE")
private val EC_CHOICES = listOf("L", "M", "Q", "H")

private fun ecLevelOf(name: String): ErrorCorrectionLevel = when (name) {
    "L" -> ErrorCorrectionLevel.L
    "Q" -> ErrorCorrectionLevel.Q
    "H" -> ErrorCorrectionLevel.H
    else -> ErrorCorrectionLevel.M
}

/**
 * 製作: build a QR (text / URL / Wi-Fi / contact / phone / email /
 * SMS / location) or a 1D barcode, then save it to Downloads or
 * share it. QR colours, error correction and a centre icon are
 * adjustable and the preview re-renders live.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    prefill: String? = null,
    defaultEcLevel: String = "M",
    initialDraft: com.tuxunqr.android.data.CreateDraft? = null,
    onDraftChange: (com.tuxunqr.android.data.CreateDraft) -> Unit = {},
    templates: List<com.tuxunqr.android.data.CreateTemplate> = emptyList(),
    onSaveTemplate: (com.tuxunqr.android.data.CreateDraft) -> Unit = {},
    onDeleteTemplate: (Long) -> Unit = {},
    /** Recently used type keys, most recent first (v1.0.63); the
     *  type row renders them first. Empty = the original order. */
    recentTypeKeys: List<String> = emptyList(),
    /** Called once per successful generation with the type key. */
    onTypeUsed: (String) -> Unit = {},
    onBack: () -> Unit,
    onCreated: (String, String) -> Unit,
    onCreatedBatch: (List<Pair<String, String>>) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val draft = initialDraft

    var type by remember {
        mutableStateOf(
            if (prefill != null) CreateType.TEXT
            else draft?.type?.let { saved ->
                CreateType.entries.firstOrNull { it.name == saved }
            } ?: CreateType.TEXT
        )
    }
    var text by remember { mutableStateOf(prefill ?: draft?.text ?: "") }
    // Encrypted-text fields (v1.0.107): deliberately NOT seeded
    // from the draft and never written into it — the plaintext and
    // the password stay in memory only.
    var secretText by remember { mutableStateOf("") }
    var secretPassword by remember { mutableStateOf("") }
    // Secret form choice (v1.0.108): plain QR carrying the
    // envelope, or a noise code; the noise form may also skip
    // encryption (camouflage only — the form copy says so).
    var secretFormNoise by remember { mutableStateOf(false) }
    var secretNoiseEncrypt by remember { mutableStateOf(true) }

    /** Payload bytes the current secret form would carry. */
    fun secretPayloadBytes(): Int {
        val textBytes = secretText.toByteArray(Charsets.UTF_8).size
        return if (secretFormNoise && !secretNoiseEncrypt) {
            textBytes
        } else {
            com.tuxunqr.android.qr.SecretEnvelope.binaryLength(textBytes)
        }
    }
    var url by remember { mutableStateOf(draft?.url ?: "") }
    var ssid by remember { mutableStateOf(draft?.ssid ?: "") }
    var wifiPassword by remember { mutableStateOf(draft?.wifiPassword ?: "") }
    var wifiSecurity by remember { mutableStateOf(draft?.wifiSecurity ?: "WPA") }
    var wifiHidden by remember { mutableStateOf(draft?.wifiHidden ?: false) }
    var name by remember { mutableStateOf(draft?.name ?: "") }
    var phone by remember { mutableStateOf(draft?.phone ?: "") }
    var phone2 by remember { mutableStateOf(draft?.phone2 ?: "") }
    var email by remember { mutableStateOf(draft?.email ?: "") }
    var org by remember { mutableStateOf(draft?.org ?: "") }
    var contactAddress by remember { mutableStateOf(draft?.contactAddress ?: "") }
    var contactUrl by remember { mutableStateOf(draft?.contactUrl ?: "") }
    var contactNote by remember { mutableStateOf(draft?.contactNote ?: "") }
    var telNumber by remember { mutableStateOf(draft?.telNumber ?: "") }
    var mailAddress by remember { mutableStateOf(draft?.mailAddress ?: "") }
    var mailSubject by remember { mutableStateOf(draft?.mailSubject ?: "") }
    var mailBody by remember { mutableStateOf(draft?.mailBody ?: "") }
    var smsNumber by remember { mutableStateOf(draft?.smsNumber ?: "") }
    var smsBody by remember { mutableStateOf(draft?.smsBody ?: "") }
    var latitude by remember { mutableStateOf(draft?.latitude ?: "") }
    var longitude by remember { mutableStateOf(draft?.longitude ?: "") }
    var geoQuery by remember { mutableStateOf(draft?.geoQuery ?: "") }
    var eventTitle by remember { mutableStateOf(draft?.eventTitle ?: "") }
    var eventAllDay by remember { mutableStateOf(draft?.eventAllDay ?: false) }
    var eventStart by remember { mutableStateOf(draft?.eventStart ?: "") }
    var eventEnd by remember { mutableStateOf(draft?.eventEnd ?: "") }
    var eventLocation by remember { mutableStateOf(draft?.eventLocation ?: "") }
    var eventDescription by remember { mutableStateOf(draft?.eventDescription ?: "") }
    var barcodeFormat by remember { mutableStateOf(draft?.barcodeFormat ?: "CODE_128") }
    var barcodeInput by remember { mutableStateOf(draft?.barcodeInput ?: "") }

    var generatedPayload by remember { mutableStateOf<String?>(null) }
    var generatedFormat by remember { mutableStateOf("QR_CODE") }
    var lastRecorded by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Batch mode (text / barcode types): one input line, one code.
    var batchMode by remember { mutableStateOf(draft?.batchMode ?: false) }
    var batchResults by remember {
        mutableStateOf<List<com.tuxunqr.android.qr.BatchGenerateLogic.Planned>?>(null)
    }
    var lastBatchKey by remember { mutableStateOf<String?>(null) }
    val batchSupported = type == CreateType.TEXT || type == CreateType.BARCODE
    // The format the current batch results were planned with
    // (v1.0.93). The plan itself does not carry a format, and the
    // result area renders after the fact — without this snapshot,
    // changing the format dropdown after generating would render
    // the old plan's payloads in the new format. The snapshot is
    // born and cleared together with batchResults; every place
    // that clears the results goes through clearBatchResults().
    var batchResultFormat by remember { mutableStateOf<String?>(null) }
    fun clearBatchResults() {
        batchResults = null
        batchResultFormat = null
    }

    // Batch import (v1.0.37): a picked text file's lines append
    // into the same batch box state manual typing uses. Reading
    // runs on IO with every failure funnelled into a snackbar;
    // the merge rules live in BatchImportLogic.
    val batchImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val outcome = kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO
            ) {
                try {
                    val bytes = context.contentResolver.openInputStream(uri)
                        ?.use { it.readBytes() }
                    if (bytes == null ||
                        bytes.size > com.tuxunqr.android.qr.BatchImportLogic.MAX_FILE_BYTES
                    ) {
                        null
                    } else {
                        com.tuxunqr.android.qr.BatchImportLogic.merge(
                            if (type == CreateType.TEXT) text else barcodeInput,
                            String(bytes, Charsets.UTF_8)
                        )
                    }
                } catch (e: Exception) {
                    null
                }
            }
            if (outcome == null) {
                snackbar.showSnackbar(tr("讀不到這個文件，換一個試試", lang))
            } else {
                if (type == CreateType.TEXT) {
                    text = outcome.text
                } else {
                    barcodeInput = outcome.text
                }
                clearBatchResults()
                snackbar.showSnackbar(
                    when {
                        outcome.addedLines == 0 && outcome.truncated ->
                            tr("批量框已經滿了（一次最多 50 行），先清掉一些再導入", lang)
                        outcome.addedLines == 0 ->
                            tr("這個文件裡沒有可用的內容", lang)
                        outcome.truncated ->
                            tr("已導入 %s 行，一次最多 50 行，多出的沒有收", lang).format(outcome.addedLines)
                        else -> tr("已導入 %s 行", lang).format(outcome.addedLines)
                    }
                )
            }
        }
    }

    // QR appearance options
    var fgChoice by remember { mutableStateOf(draft?.fgChoice ?: "THEME") }
    var ecChoice by remember { mutableStateOf(draft?.ecChoice ?: defaultEcLevel) }
    var centerIcon by remember { mutableStateOf(draft?.centerIcon ?: false) }
    // Save size for generated images (preview size never changes).
    var saveSize by remember {
        mutableStateOf(
            com.tuxunqr.android.qr.ImageSizeLogic.normalize(draft?.saveSize ?: 1024)
        )
    }
    // 1D barcode image height tier (v1.0.90); rides in the draft
    // like the save size, so templates and backups carry it too.
    var barcodeHeight by remember {
        mutableStateOf(
            com.tuxunqr.android.qr.ImageSizeLogic.normalizeHeightTier(
                draft?.barcodeHeight
            )
        )
    }
    var savingAll by remember { mutableStateOf(false) }
    var sharingAll by remember { mutableStateOf(false) }
    // Optional one-line caption printed under a saved/shared single
    // code image. Ephemeral by design: not part of the draft, the
    // templates or the history — it only rides along with the image.
    var caption by remember { mutableStateOf("") }

    /** The whole form as a draft — used for draft persistence and
     *  for saving the form as a reusable template. */
    fun snapshotDraft() = com.tuxunqr.android.data.CreateDraft(
        type = type.name,
        text = text, url = url, ssid = ssid,
        wifiPassword = wifiPassword, wifiSecurity = wifiSecurity,
        wifiHidden = wifiHidden,
        name = name, phone = phone, phone2 = phone2, email = email, org = org,
        contactAddress = contactAddress, contactUrl = contactUrl,
        contactNote = contactNote,
        telNumber = telNumber, mailAddress = mailAddress,
        mailSubject = mailSubject, mailBody = mailBody,
        smsNumber = smsNumber,
        smsBody = smsBody, latitude = latitude, longitude = longitude,
        geoQuery = geoQuery,
        eventTitle = eventTitle, eventAllDay = eventAllDay, eventStart = eventStart,
        eventEnd = eventEnd, eventLocation = eventLocation,
        eventDescription = eventDescription,
        barcodeFormat = barcodeFormat, barcodeInput = barcodeInput,
        batchMode = batchMode, fgChoice = fgChoice,
        ecChoice = ecChoice, centerIcon = centerIcon,
        saveSize = saveSize, barcodeHeight = barcodeHeight
    )

    /** Fill the whole form from a saved template (or a recreate). */
    fun applyDraft(d: com.tuxunqr.android.data.CreateDraft) {
        type = CreateType.entries.firstOrNull { it.name == d.type } ?: CreateType.TEXT
        text = d.text; url = d.url; ssid = d.ssid
        wifiPassword = d.wifiPassword; wifiSecurity = d.wifiSecurity
        wifiHidden = d.wifiHidden
        name = d.name; phone = d.phone; phone2 = d.phone2
        email = d.email; org = d.org
        contactAddress = d.contactAddress; contactUrl = d.contactUrl
        contactNote = d.contactNote
        telNumber = d.telNumber; mailAddress = d.mailAddress
        mailSubject = d.mailSubject; mailBody = d.mailBody
        smsNumber = d.smsNumber
        smsBody = d.smsBody; latitude = d.latitude; longitude = d.longitude
        geoQuery = d.geoQuery
        eventTitle = d.eventTitle; eventAllDay = d.eventAllDay
        eventStart = d.eventStart
        eventEnd = d.eventEnd; eventLocation = d.eventLocation
        eventDescription = d.eventDescription
        barcodeFormat = d.barcodeFormat; barcodeInput = d.barcodeInput
        batchMode = d.batchMode; fgChoice = d.fgChoice
        ecChoice = d.ecChoice; centerIcon = d.centerIcon
        saveSize = com.tuxunqr.android.qr.ImageSizeLogic.normalize(d.saveSize)
        barcodeHeight = com.tuxunqr.android.qr.ImageSizeLogic
            .normalizeHeightTier(d.barcodeHeight)
        generatedPayload = null
        clearBatchResults()
        formError = null
    }

    // Draft persistence: any field change rewrites the local draft,
    // so leaving and coming back restores the form as it was.
    androidx.compose.runtime.LaunchedEffect(
        type, text, url, ssid, wifiPassword, wifiSecurity, wifiHidden,
        name, phone, phone2,
        email, org, contactAddress, contactUrl, contactNote,
        telNumber, mailAddress, mailSubject, mailBody, smsNumber,
        smsBody, latitude, longitude, geoQuery,
        eventTitle, eventAllDay, eventStart, eventEnd,
        eventLocation, eventDescription, barcodeFormat, barcodeInput,
        batchMode, fgChoice, ecChoice, centerIcon, saveSize, barcodeHeight
    ) {
        onDraftChange(snapshotDraft())
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val fgColorInt = when (fgChoice) {
        "BLACK" -> 0xFF000000.toInt()
        "PURPLE" -> 0xFF6C4CE0.toInt()
        "PINK" -> 0xFFC2185B.toInt()
        "BLUE" -> 0xFF1565C0.toInt()
        else -> colorToArgbInt(primaryColor)
    }
    val appIconBitmap = remember(context) {
        try {
            BitmapFactory.decodeResource(context.resources, R.drawable.app_icon)
        } catch (e: Exception) {
            null
        }
    }

    val barcodeValidation = remember(barcodeFormat, barcodeInput) {
        if (barcodeInput.isBlank()) null else BarcodeLogic.validate(barcodeFormat, barcodeInput, lang)
    }
    val latValue = latitude.toDoubleOrNull()
    val lngValue = longitude.toDoubleOrNull()
    val locationError = when {
        latitude.isBlank() && longitude.isBlank() -> null
        latValue == null || lngValue == null -> tr("經緯度要填數字，例如 31.2304 和 121.4737", lang)
        latValue !in -90.0..90.0 -> tr("緯度要在 -90 到 90 之間", lang)
        lngValue !in -180.0..180.0 -> tr("經度要在 -180 到 180 之間", lang)
        else -> null
    }

    // Calendar-event times: strict text shape, plain-language errors.
    val eventStartMs = remember(eventStart) {
        if (eventStart.isBlank()) null
        else com.tuxunqr.android.qr.EventTimeLogic.parse(eventStart)
    }
    val eventEndMs = remember(eventEnd) {
        if (eventEnd.isBlank()) null
        else com.tuxunqr.android.qr.EventTimeLogic.parse(eventEnd)
    }
    val eventError = when {
        type != CreateType.EVENT -> null
        eventStart.isNotBlank() && eventStartMs == null ->
            tr("開始時間格式不對，按 2026-12-01 10:00 這樣填（年月日 + 時間）", lang)
        eventEnd.isNotBlank() && eventEndMs == null ->
            tr("結束時間格式不對，按 2026-12-01 11:00 這樣填（年月日 + 時間）", lang)
        // All-day events compare by calendar date: the end date
        // IS the last day, so ending on the start date is a
        // valid single-day event; only an earlier date is wrong.
        eventAllDay && eventStartMs != null && eventEndMs != null &&
            com.tuxunqr.android.qr.EventTimeLogic.localDateOf(eventEndMs) <
            com.tuxunqr.android.qr.EventTimeLogic.localDateOf(eventStartMs) ->
            tr("結束日期不能早於開始日期", lang)
        !eventAllDay && eventStartMs != null && eventEndMs != null &&
            eventEndMs <= eventStartMs ->
            tr("結束時間要晚於開始時間", lang)
        else -> null
    }

    // Instant validation hints (one pure computation): error hints
    // show under their field and block generation; info hints only
    // inform. Batch mode validates per line elsewhere.
    val formHints = com.tuxunqr.android.qr.CreateValidation.hintsFor(
        type.name,
        mapOf(
            "url" to url,
            "wifiPassword" to wifiPassword,
            "wifiSecurity" to wifiSecurity,
            "telNumber" to telNumber,
            "mailAddress" to mailAddress,
            "smsNumber" to smsNumber,
            "email" to email,
            "phone" to phone
        )
    , lang)

    /**
     * The payload the current form would generate as a QR code, or
     * null while the form cannot produce one yet. Read-only mirror
     * of generate()'s builder calls, used for the capacity estimate;
     * generate() keeps its own error paths.
     */
    fun currentQrPayload(): String? = when (type) {
        CreateType.TEXT -> text.takeIf { it.isNotBlank() }
        CreateType.URL -> if (url.isNotBlank()) {
            QrBuilders.normalizeUrlInput(url)
        } else {
            null
        }
        CreateType.WIFI -> if (ssid.isNotBlank()) {
            QrBuilders.buildWifi(
                ssid, wifiPassword.ifBlank { null }, wifiSecurity, wifiHidden
            )
        } else {
            null
        }
        CreateType.CONTACT -> if (name.isNotBlank()) {
            QrBuilders.buildVCard(
                name, phone.ifBlank { null }, email.ifBlank { null }, org.ifBlank { null },
                contactAddress.ifBlank { null }, contactUrl.ifBlank { null },
                contactNote.ifBlank { null }, phone2.ifBlank { null }
            )
        } else {
            null
        }
        CreateType.PHONE -> if (telNumber.isNotBlank()) {
            QrBuilders.buildTel(telNumber)
        } else {
            null
        }
        CreateType.EMAIL -> if (mailAddress.isNotBlank()) {
            QrBuilders.buildMailto(
                mailAddress, mailSubject.ifBlank { null }, mailBody.ifBlank { null }
            )
        } else {
            null
        }
        CreateType.SMS -> if (smsNumber.isNotBlank()) {
            QrBuilders.buildSms(smsNumber, smsBody.ifBlank { null })
        } else {
            null
        }
        CreateType.LOCATION -> {
            val la = latValue
            val lo = lngValue
            if (la != null && lo != null && locationError == null) {
                QrBuilders.buildGeo(la, lo, geoQuery.ifBlank { null })
            } else {
                null
            }
        }
        CreateType.BARCODE -> null
        CreateType.SECRET -> if (
            secretFormNoise || secretText.isBlank() ||
            secretPassword.isBlank()
        ) {
            // Noise form: capacity is the grid's, enforced in
            // canGenerate — no QR estimate applies.
            null
        } else if (
            secretText.isNotBlank() && secretPassword.isNotBlank()
        ) {
            // Capacity only needs the envelope's length; the real
            // encryption (with its deliberate KDF cost) runs once,
            // in generate(). The estimate string is never encoded.
            val len = com.tuxunqr.android.qr.SecretEnvelope
                .envelopeLength(
                    secretText.toByteArray(Charsets.UTF_8).size
                )
            "A".repeat(len)
        } else {
            null
        }
        CreateType.EVENT -> {
            val begin = eventStartMs
            if (eventTitle.isNotBlank() && begin != null && eventError == null) {
                QrBuilders.buildCalendarEvent(
                    eventTitle,
                    begin,
                    if (eventEnd.isBlank()) null else eventEndMs,
                    eventLocation.ifBlank { null },
                    eventDescription.ifBlank { null },
                    eventAllDay
                )
            } else {
                null
            }
        }
    }

    val baseCanGenerate = if (batchMode && batchSupported) {
        val raw = if (type == CreateType.TEXT) text else barcodeInput
        com.tuxunqr.android.qr.BatchGenerateLogic.splitLines(raw).isNotEmpty()
    } else when (type) {
        CreateType.TEXT -> text.isNotBlank()
        CreateType.URL -> url.isNotBlank()
        CreateType.WIFI -> ssid.isNotBlank()
        CreateType.CONTACT -> name.isNotBlank()
        CreateType.PHONE -> telNumber.isNotBlank()
        CreateType.EMAIL -> mailAddress.isNotBlank()
        CreateType.SMS -> smsNumber.isNotBlank()
        CreateType.LOCATION -> latValue != null && lngValue != null && locationError == null
        CreateType.BARCODE -> barcodeValidation is BarcodeValidation.Ok
        CreateType.SECRET -> secretText.isNotBlank() &&
            if (secretFormNoise) {
                (!secretNoiseEncrypt || secretPassword.isNotBlank()) &&
                    com.tuxunqr.android.qr.NoiseCode
                        .fits(secretPayloadBytes())
            } else {
                secretPassword.isNotBlank()
            }
        CreateType.EVENT -> eventTitle.isNotBlank() && eventStartMs != null &&
            eventError == null
    }
    val canGenerate = baseCanGenerate &&
        ((batchMode && batchSupported) || formHints.none { it.error })

    // Capacity estimate (v1.0.25): QR types estimate against the
    // payload the form would generate; barcodes count characters
    // against the format limit. Over the limit blocks generation,
    // sharing one source with the hint line above the button.
    val capacityEstimate = if ((batchMode && batchSupported) ||
        type == CreateType.BARCODE
    ) {
        null
    } else {
        currentQrPayload()?.let {
            com.tuxunqr.android.qr.CapacityLogic.estimate(it, ecChoice)
        }
    }
    val barcodeOverLimit = type == CreateType.BARCODE &&
        !(batchMode && batchSupported) &&
        com.tuxunqr.android.qr.CapacityLogic
            .barcodeOverLimit(barcodeFormat, barcodeInput)
    val canGenerateWithCapacity = canGenerate &&
        capacityEstimate?.status !=
        com.tuxunqr.android.qr.CapacityLogic.Status.OVER &&
        !barcodeOverLimit

    val generatedBitmap = remember(
        generatedPayload, generatedFormat, fgColorInt, ecChoice, centerIcon,
        appIconBitmap, barcodeHeight
    ) {
        val payload = generatedPayload ?: return@remember null
        try {
            if (generatedFormat == "NOISE") {
                // No centre icon and no colour themes on a noise
                // code: every module is data. Rendered through
                // the one shared hub like every other viewer.
                com.tuxunqr.android.util.CodeRender
                    .render(payload, "NOISE")
            } else if (generatedFormat == "QR_CODE") {
                var bmp = QrAndroid.matrixToBitmap(
                    QrCodec.encodeQrMatrix(payload, ecLevel = ecLevelOf(ecChoice)),
                    foreground = fgColorInt
                )
                if (centerIcon && appIconBitmap != null) {
                    bmp = QrAndroid.drawCenterIcon(bmp, appIconBitmap)
                }
                bmp
            } else {
                // Same hub as the save path (v1.0.197): the old
                // direct encodeBarcodeMatrix call stretched Data
                // Matrix / Aztec / PDF417 into a barcode-shaped
                // rectangle the readers cannot use. CodeRender
                // keeps each format's own geometry; for 1D
                // formats it makes the identical call this
                // branch used to make.
                com.tuxunqr.android.util.CodeRender.render(
                    payload, generatedFormat, heightTier = barcodeHeight
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    fun generateBatch() {
        val raw = if (type == CreateType.TEXT) text else barcodeInput
        val format = if (type == CreateType.TEXT) "QR_CODE" else barcodeFormat
        val lines = com.tuxunqr.android.qr.BatchGenerateLogic.splitLines(raw)
        if (lines.size > com.tuxunqr.android.qr.BatchGenerateLogic.MAX_LINES) {
            formError = tr("一次最多生成 %s 個，你這次有 %s 行，分兩批來吧", lang).format(com.tuxunqr.android.qr.BatchGenerateLogic.MAX_LINES, lines.size)
            clearBatchResults()
            return
        }
        val planned = com.tuxunqr.android.qr.BatchGenerateLogic.plan(lines, format, lang)
        batchResults = planned
        batchResultFormat = format
        if (planned.any {
                it is com.tuxunqr.android.qr.BatchGenerateLogic.Planned.Ok
            }
        ) {
            onTypeUsed(type.name)
        }
        generatedPayload = null
        val key = com.tuxunqr.android.qr.BatchGenerateLogic.batchKey(lines, format)
        if (key != lastBatchKey) {
            val okItems = planned.filterIsInstance<
                com.tuxunqr.android.qr.BatchGenerateLogic.Planned.Ok
                >().map { it.payload to format }
            if (okItems.isNotEmpty()) {
                onCreatedBatch(okItems)
                lastBatchKey = key
            }
        }
    }

    fun generate() {
        formError = null
        if (batchMode && batchSupported) {
            generateBatch()
            return
        }
        val payload: String
        val format: String
        when (type) {
            CreateType.TEXT -> { payload = text; format = "QR_CODE" }
            CreateType.URL -> { payload = QrBuilders.normalizeUrlInput(url); format = "QR_CODE" }
            CreateType.WIFI -> {
                payload = QrBuilders.buildWifi(
                    ssid, wifiPassword.ifBlank { null }, wifiSecurity, wifiHidden
                )
                format = "QR_CODE"
            }
            CreateType.CONTACT -> {
                payload = QrBuilders.buildVCard(
                    name, phone.ifBlank { null }, email.ifBlank { null }, org.ifBlank { null },
                    contactAddress.ifBlank { null }, contactUrl.ifBlank { null },
                    contactNote.ifBlank { null }, phone2.ifBlank { null }
                )
                format = "QR_CODE"
            }
            CreateType.PHONE -> { payload = QrBuilders.buildTel(telNumber); format = "QR_CODE" }
            CreateType.EMAIL -> {
                payload = QrBuilders.buildMailto(
                    mailAddress, mailSubject.ifBlank { null }, mailBody.ifBlank { null }
                )
                format = "QR_CODE"
            }
            CreateType.SMS -> {
                payload = QrBuilders.buildSms(smsNumber, smsBody.ifBlank { null })
                format = "QR_CODE"
            }
            CreateType.LOCATION -> {
                val la = latValue; val lo = lngValue
                if (la == null || lo == null) {
                    formError = locationError ?: tr("經緯度要填數字", lang)
                    return
                }
                payload = QrBuilders.buildGeo(la, lo, geoQuery.ifBlank { null })
                format = "QR_CODE"
            }
            CreateType.BARCODE -> {
                when (val v = BarcodeLogic.validate(barcodeFormat, barcodeInput, lang)) {
                    is BarcodeValidation.Ok -> { payload = v.value; format = barcodeFormat }
                    is BarcodeValidation.Error -> {
                        formError = v.message
                        return
                    }
                }
            }
            CreateType.SECRET -> {
                if (secretFormNoise) {
                    // The recorded payload is the envelope text
                    // (encrypted) or the text itself (plain):
                    // CodeRender re-derives the noise payload
                    // from it, and the history entry reopens as
                    // the same noise code.
                    payload = if (secretNoiseEncrypt) {
                        com.tuxunqr.android.qr.SecretEnvelope
                            .encrypt(secretText, secretPassword)
                    } else {
                        secretText
                    }
                    format = "NOISE"
                } else {
                    payload = com.tuxunqr.android.qr.SecretEnvelope
                        .encrypt(secretText, secretPassword)
                    format = "QR_CODE"
                }
            }
            CreateType.EVENT -> {
                val begin = eventStartMs
                if (begin == null || eventError != null) {
                    formError = eventError ?: tr("先把開始時間填對", lang)
                    return
                }
                payload = QrBuilders.buildCalendarEvent(
                    eventTitle,
                    begin,
                    if (eventEnd.isBlank()) null else eventEndMs,
                    eventLocation.ifBlank { null },
                    eventDescription.ifBlank { null },
                    eventAllDay
                )
                format = "QR_CODE"
            }
        }
        // Verify it really encodes before showing anything.
        try {
            if (format == "QR_CODE") {
                QrCodec.encodeQrMatrix(payload, ecLevel = ecLevelOf(ecChoice))
            } else if (format == "NOISE") {
                val (bytes, encrypted) =
                    com.tuxunqr.android.qr.NoiseCode
                        .payloadBytesFor(payload)
                        ?: throw IllegalStateException("noise payload")
                com.tuxunqr.android.qr.NoiseCode
                    .encode(bytes, encrypted)
                    ?: throw IllegalStateException("noise capacity")
            } else {
                // 1D and 2D alike go through the one shared hub
                // (v1.0.197): encodeBarcodeMatrix renders a Data
                // Matrix into a wide rectangle the readers cannot
                // use, while CodeRender keeps each format's own
                // geometry — and it is also height-tier aware,
                // which this check previously was not.
                com.tuxunqr.android.util.CodeRender.render(
                    payload, format, heightTier = barcodeHeight
                ) ?: throw IllegalStateException("render")
            }
        } catch (e: Exception) {
            formError = tr("內容太長或格式不支持，這張碼生成不了", lang)
            return
        }
        generatedPayload = payload
        generatedFormat = format
        onTypeUsed(type.name)
        if (payload != lastRecorded) {
            onCreated(payload, format)
            lastRecorded = payload
        }
    }

    /**
     * Classic create page (v1.0.270 and earlier): the Scaffold
     * block moved out of the CreateScreen body verbatim, only
     * re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicCreateLayout() {
        Scaffold(
            topBar = { BackTopBar(tr("製作QR", lang), onBack) },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            // The page body is built as two sections so wide windows
            // can split them into two columns (form left, preview
            // right); narrow windows stack them in one scrolling
            // column, in the original order, unchanged.
            val formSection: @Composable () -> Unit = {
                // Type row order is fixed when the page opens: types
                // used most recently come first (v1.0.63), the rest
                // keep the enum order. Recording a use never reshuffles
                // the row under the user's finger — the new order
                // applies on the next visit.
                val orderedCreateTypes = remember(recentTypeKeys) {
                    com.tuxunqr.android.qr.RecentCreateTypes.orderedTypes(
                        CreateType.entries.map { it.name }, recentTypeKeys
                    ).map { CreateType.valueOf(it) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(orderedCreateTypes) { item ->
                        FilterChip(
                            selected = type == item,
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                type = item
                                generatedPayload = null
                                formError = null
                                clearBatchResults()
                            },
                            label = { Text(item.displayName(lang)) }
                        )
                    }
                }
                if (batchSupported) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("批量生成", lang), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                tr("每行一個內容，一次生成多個", lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = batchMode,
                            // Accessibility (v1.0.219): this row is not
                            // clickable, so an unnamed switch would
                            // announce bare "switch" — name it like the
                            // v1.0.118 switches.
                            modifier = Modifier.semantics {
                                contentDescription = tr("批量生成", lang)
                            },
                            onCheckedChange = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                batchMode = it
                                clearBatchResults()
                                formError = null
                            }
                        )
                    }
                }
                if (batchMode && batchSupported) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            batchImportLauncher.launch(arrayOf("text/plain"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr("從文件導入", lang)) }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("常用模板", lang), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.weight(1f))
                    androidx.compose.material3.TextButton(
                        onClick = {
                            // The encrypted type never templates
                            // (v1.0.107): its fields are not in the
                            // draft at all, so a saved template would
                            // restore an empty form and lie about it.
                            if (type == CreateType.SECRET) {
                                scope.launch {
                                    snackbar.showSnackbar(
                                        tr("加密文字不存模板：內容和密碼都不落盤", lang)
                                    )
                                }
                            } else {
                                onSaveTemplate(snapshotDraft())
                                scope.launch {
                                    snackbar.showSnackbar(tr("已存為模板", lang))
                                }
                            }
                        }
                    ) { Text(tr("存為模板", lang)) }
                }
                if (templates.isEmpty()) {
                    Text(
                        tr("把常做的內容存成模板，下次點一下就填好整張表單。", lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(templates, key = { it.id }) { template ->
                            Card(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    applyDraft(template.draft)
                                    scope.launch {
                                        snackbar.showSnackbar(tr("已套用模板「%s」", lang).format(template.name))
                                    }
                                },
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        template.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(
                                            start = 12.dp, top = 8.dp, bottom = 8.dp
                                        )
                                    )
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            onDeleteTemplate(template.id)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        androidx.compose.material3.Icon(
                                            Icons.Filled.Close,
                                            contentDescription = tr("刪除模板「%s」", lang).format(template.name),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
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
                                Field(
                                    value = text,
                                    onValueChange = { text = it; clearBatchResults() },
                                    label = if (batchMode) tr("文字內容（一行一個）", lang) else tr("文字內容", lang),
                                    multiLine = true
                                )
                            }
                            CreateType.URL -> {
                                Field(value = url, onValueChange = { url = it }, label = tr("網址（可不寫 https://）", lang))
                                formHints.filter { it.field == "url" }.forEach {
                                    ValidationHintLine(it)
                                }
                            }
                            CreateType.WIFI -> {
                                Field(value = ssid, onValueChange = { ssid = it }, label = tr("WiFi 名稱（SSID）", lang))
                                Field(value = wifiPassword, onValueChange = { wifiPassword = it }, label = tr("WiFi 密碼", lang))
                                SecurityDropdown(selected = wifiSecurity, onSelect = { wifiSecurity = it })
                                formHints.filter { it.field == "wifiPassword" }.forEach {
                                    ValidationHintLine(it)
                                }
                                FormSwitchRow(
                                    label = tr("隱藏網絡", lang),
                                    description = tr("這個 WiFi 沒有廣播自己的名字時打開，掃碼的手機才能直接連上", lang),
                                    checked = wifiHidden,
                                    onCheckedChange = { wifiHidden = it }
                                )
                            }
                            CreateType.CONTACT -> {
                                Field(value = name, onValueChange = { name = it }, label = tr("姓名", lang))
                                Field(value = phone, onValueChange = { phone = it }, label = tr("電話（可選）", lang))
                                formHints.filter { it.field == "phone" }.forEach {
                                    ValidationHintLine(it)
                                }
                                Field(value = phone2, onValueChange = { phone2 = it }, label = tr("第二個電話（可選）", lang))
                                Field(value = email, onValueChange = { email = it }, label = tr("郵箱（可選）", lang))
                                formHints.filter { it.field == "email" }.forEach {
                                    ValidationHintLine(it)
                                }
                                Field(value = org, onValueChange = { org = it }, label = tr("公司（可選）", lang))
                                Field(value = contactAddress, onValueChange = { contactAddress = it }, label = tr("地址（可選）", lang))
                                Field(value = contactUrl, onValueChange = { contactUrl = it }, label = tr("網址（可選）", lang))
                                Field(value = contactNote, onValueChange = { contactNote = it }, label = tr("備註（可選）", lang), multiLine = true)
                            }
                            CreateType.PHONE -> {
                                Field(value = telNumber, onValueChange = { telNumber = it }, label = tr("電話號碼", lang))
                                formHints.filter { it.field == "telNumber" }.forEach {
                                    ValidationHintLine(it)
                                }
                            }
                            CreateType.EMAIL -> {
                                Field(value = mailAddress, onValueChange = { mailAddress = it }, label = tr("郵箱地址", lang))
                                formHints.filter { it.field == "mailAddress" }.forEach {
                                    ValidationHintLine(it)
                                }
                                Field(value = mailSubject, onValueChange = { mailSubject = it }, label = tr("主題（可選）", lang))
                                Field(value = mailBody, onValueChange = { mailBody = it }, label = tr("正文（可選）", lang), multiLine = true)
                            }
                            CreateType.SMS -> {
                                Field(value = smsNumber, onValueChange = { smsNumber = it }, label = tr("手機號碼", lang))
                                formHints.filter { it.field == "smsNumber" }.forEach {
                                    ValidationHintLine(it)
                                }
                                Field(value = smsBody, onValueChange = { smsBody = it }, label = tr("短信內容（可選）", lang), multiLine = true)
                            }
                            CreateType.LOCATION -> {
                                Field(value = latitude, onValueChange = { latitude = it }, label = tr("緯度（例如 31.2304）", lang))
                                Field(value = longitude, onValueChange = { longitude = it }, label = tr("經度（例如 121.4737）", lang))
                                Field(value = geoQuery, onValueChange = { geoQuery = it }, label = tr("地點名稱（可選）", lang))
                                if (locationError != null) {
                                    Text(
                                        locationError!!,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            CreateType.EVENT -> {
                                Field(value = eventTitle, onValueChange = { eventTitle = it }, label = tr("標題", lang))
                                FormSwitchRow(
                                    label = tr("全天事件", lang),
                                    description = tr("只按日期算，不帶具體時間；結束日期就是最後一天", lang),
                                    checked = eventAllDay,
                                    onCheckedChange = { eventAllDay = it }
                                )
                                Field(value = eventStart, onValueChange = { eventStart = it }, label = if (eventAllDay) tr("開始日期（2026-12-01 00:00）", lang) else tr("開始時間（2026-12-01 10:00）", lang))
                                Field(value = eventEnd, onValueChange = { eventEnd = it }, label = if (eventAllDay) tr("結束日期（可選，不填就是當天一天）", lang) else tr("結束時間（可選，不填按 1 小時算）", lang))
                                Field(value = eventLocation, onValueChange = { eventLocation = it }, label = tr("地點（可選）", lang))
                                Field(value = eventDescription, onValueChange = { eventDescription = it }, label = tr("備註（可選）", lang), multiLine = true)
                                if (eventError != null) {
                                    Text(
                                        eventError!!,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            CreateType.SECRET -> {
                                Field(
                                    value = secretText,
                                    onValueChange = { secretText = it },
                                    label = if (secretFormNoise &&
                                        !secretNoiseEncrypt
                                    ) {
                                        tr("要藏起來的內容", lang)
                                    } else {
                                        tr("要加密的內容", lang)
                                    },
                                    multiLine = true
                                )
                                Row(
                                    horizontalArrangement =
                                        Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = !secretFormNoise,
                                        onClick = {
                                            com.tuxunqr.android.util
                                                .Feedback.lightTap(context)
                                            secretFormNoise = false
                                        },
                                        label = { Text(tr("普通 QR", lang)) }
                                    )
                                    FilterChip(
                                        selected = secretFormNoise,
                                        onClick = {
                                            com.tuxunqr.android.util
                                                .Feedback.lightTap(context)
                                            secretFormNoise = true
                                        },
                                        label = { Text(tr("噪點碼", lang)) }
                                    )
                                }
                                if (secretFormNoise) {
                                    Row(
                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {
                                        Switch(
                                            checked = secretNoiseEncrypt,
                                            onCheckedChange = {
                                                com.tuxunqr.android.util
                                                    .Feedback.lightTap(context)
                                                secretNoiseEncrypt = it
                                            },
                                            modifier = Modifier.semantics {
                                                contentDescription =
                                                    tr("加密（需要密碼）", lang)
                                            }
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            tr("加密（需要密碼）", lang),
                                            style = MaterialTheme.typography
                                                .bodyMedium
                                        )
                                    }
                                }
                                if (!secretFormNoise || secretNoiseEncrypt) {
                                    Field(
                                        value = secretPassword,
                                        onValueChange = {
                                            secretPassword = it
                                        },
                                        label = tr("密碼", lang)
                                    )
                                }
                                Text(
                                    when {
                                        !secretFormNoise ->
                                            tr("生成的是普通 QR：任何 App ", lang) +
                                                tr("都能掃，但看到的只是", lang) +
                                                tr("一串密文，只有知道密碼", lang) +
                                                tr("的人能解開。密碼和內容", lang) +
                                                tr("不會存進草稿或模板。", lang)
                                        secretNoiseEncrypt ->
                                            tr("噪點碼沒有定位角，整幅是", lang) +
                                                tr("噪點樣方塊：別的掃碼 ", lang) +
                                                tr("App 認不出這是碼，只有", lang) +
                                                tr("本 App 能讀，讀出後一樣", lang) +
                                                tr("要輸密碼。噪點碼裝得下", lang) +
                                                tr("的內容不多（最多約 ", lang) +
                                                tr("244 個英文字節的明文）。", lang)
                                        else ->
                                            tr("噪點碼不加密只有偽裝、", lang) +
                                                tr("沒有真加密：拿到本 ", lang) +
                                                tr("App 的人掃了就能直接", lang) +
                                                tr("看內容，別拿它當保險箱。", lang)
                                    },
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            CreateType.BARCODE -> {
                                BarcodeFormatDropdown(
                                    selected = barcodeFormat,
                                    onSelect = {
                                        barcodeFormat = it
                                        // In batch mode the old plan belongs
                                        // to the old format — clear it, same
                                        // rule as editing the input (v1.0.93).
                                        if (batchMode) clearBatchResults()
                                    }
                                )
                                Field(
                                    value = barcodeInput,
                                    onValueChange = { barcodeInput = it; clearBatchResults() },
                                    label = if (batchMode) tr("條碼內容（一行一個）", lang) else tr("條碼內容", lang),
                                    multiLine = batchMode
                                )
                                if (!batchMode) {
                                    when (val v = barcodeValidation) {
                                        is BarcodeValidation.Error -> Text(
                                            v.message,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        is BarcodeValidation.Ok -> if (v.value != barcodeInput.trim()) {
                                            Text(
                                                if (barcodeFormat == "CODABAR") {
                                                    tr("將按 %s 生成（已自動補上起止符或轉大寫）", lang).format(v.value)
                                                } else {
                                                    tr("將按 %s 生成（已自動補校驗位或轉大寫）", lang).format(v.value)
                                                },
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        null -> Unit
                                    }
                                }
                            }
                        }
                    }
                }

                if (formError != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        formError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (capacityEstimate != null) {
                    Spacer(Modifier.height(12.dp))
                    val estimate = capacityEstimate
                    Text(
                        when (estimate.status) {
                            com.tuxunqr.android.qr.CapacityLogic.Status.OVER ->
                                tr("內容超出這張碼的容量上限（最多約 ", lang) +
                                    "${com.tuxunqr.android.qr.CapacityLogic.maxBytes(ecChoice)}" +
                                    tr(" 字節），刪短一點再試", lang)
                            com.tuxunqr.android.qr.CapacityLogic.Status.NEAR ->
                                tr("內容約佔這張碼容量的 %s%%", lang).format(estimate.usagePercent) +
                                    tr("（%s 級糾錯），快到上限了", lang).format(ecChoice)
                            else ->
                                tr("內容約佔這張碼容量的 %s%%", lang).format(estimate.usagePercent) +
                                    tr("（%s 級糾錯）", lang).format(ecChoice)
                        },
                        color = when (estimate.status) {
                            com.tuxunqr.android.qr.CapacityLogic.Status.OVER ->
                                MaterialTheme.colorScheme.error
                            com.tuxunqr.android.qr.CapacityLogic.Status.NEAR ->
                                MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (type == CreateType.BARCODE && !(batchMode && batchSupported) &&
                    barcodeInput.isNotBlank()
                ) {
                    val limit = com.tuxunqr.android.qr.CapacityLogic
                        .barcodeLimit(barcodeFormat)
                    if (limit != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            tr("已填 %s", lang).format(com.tuxunqr.android.qr.CapacityLogic.barcodeCount(barcodeInput)) +
                                tr(" 字，這種條碼上限 %s 字", lang).format(limit),
                            color = if (barcodeOverLimit) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Fill-in example (v1.0.40): one tap fills this type's
                // form with a ready-to-generate example through the
                // same applyDraft channel templates use. The user's
                // appearance picks stay untouched, and the snackbar's
                // undo restores the form exactly as it was.
                // No fill-in example for the encrypted type
                // (v1.0.107): an example would need a preset password,
                // which teaches exactly the wrong habit.
                if (!(batchMode && batchSupported) &&
                    type != CreateType.SECRET
                ) {
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            val before = snapshotDraft()
                            val startMs = System.currentTimeMillis() +
                                7L * 24 * 3_600_000L
                            val example = com.tuxunqr.android.qr.CreateExamples
                                .forType(
                                    type.name,
                                    com.tuxunqr.android.qr.EventTimeLogic
                                        .format(startMs),
                                    com.tuxunqr.android.qr.EventTimeLogic
                                        .format(
                                            startMs +
                                                com.tuxunqr.android.qr
                                                    .EventTimeLogic.ONE_HOUR_MS
                                        ),
                                    lang
                                )
                            applyDraft(
                                example.copy(
                                    fgChoice = fgChoice,
                                    ecChoice = ecChoice,
                                    centerIcon = centerIcon,
                                    saveSize = saveSize,
                                    batchMode = batchMode
                                )
                            )
                            scope.launch {
                                val result = snackbar.showSnackbar(
                                    message = tr("已填入範例，可以改成你自己的內容", lang),
                                    actionLabel = tr("撤銷", lang),
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    applyDraft(before)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text(tr("填入範例", lang)) }
                }

                Spacer(Modifier.height(20.dp))
                val generateInteraction = remember { MutableInteractionSource() }
                val generateScale = rememberPressScale(generateInteraction)
                Button(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        generate()
                    },
                    enabled = canGenerateWithCapacity,
                    interactionSource = generateInteraction,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .graphicsLayer {
                            scaleX = generateScale
                            scaleY = generateScale
                        },
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Text(
                        when {
                            batchMode && batchSupported -> tr("批量生成", lang)
                            type == CreateType.BARCODE -> tr("生成條碼", lang)
                            else -> tr("生成 QR 碼", lang)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

            }

            val previewSection: @Composable () -> Unit = {
                AnimatedVisibility(
                    visible = generatedBitmap != null,
                    enter = scaleIn(initialScale = 0.85f) + fadeIn()
                ) {
                    Column {
                        Spacer(Modifier.height(24.dp))
                        if (generatedFormat == "QR_CODE") {
                            QrAppearanceOptions(
                                fgChoice = fgChoice,
                                onFgChoice = { fgChoice = it },
                                ecChoice = ecChoice,
                                onEcChoice = { ecChoice = it },
                                centerIcon = centerIcon,
                                onCenterIcon = { centerIcon = it }
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                        ZoomableCodeCard(
                            bitmap = generatedBitmap,
                            wide = com.tuxunqr.android.qr.ImageSizeLogic
                                .isOneDimensional(generatedFormat)
                        )
                        Spacer(Modifier.height(16.dp))
                        SaveSizeRow(saveSize = saveSize, onSelect = { saveSize = it })
                        if (com.tuxunqr.android.qr.ImageSizeLogic
                                .isOneDimensional(generatedFormat)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            BarcodeHeightRow(
                                tier = barcodeHeight,
                                onSelect = { barcodeHeight = it }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            label = { Text(tr("圖片標題（可選）", lang)) },
                            supportingText = { Text(tr("保存或分享時印在碼圖下方，留空就是純碼圖", lang)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = generatedBitmap ?: return@FilledTonalButton
                                    val fileName = FileNames.codeImageFileName(System.currentTimeMillis())
                                    when (val result = Actions.saveBitmapToDownloads(
                                        context,
                                        com.tuxunqr.android.util.CodeRender.exitBitmap(
                                            bmp, generatedFormat, saveSize,
                                            barcodeHeight, caption
                                        ),
                                        fileName
                                    , lang)) {
                                        is Actions.SaveImageResult.Ok ->
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                            }
                                        is Actions.SaveImageResult.Failed ->
                                            scope.launch {
                                                com.tuxunqr.android.util.Feedback.error(context)
                                                snackbar.showSnackbar(result.reason)
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shape = MaterialTheme.shapes.extraLarge
                            ) { Text(tr("保存到下載", lang)) }
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = generatedBitmap
                                        ?: return@FilledTonalButton
                                    if (!Actions.shareBitmap(
                                            context,
                                            com.tuxunqr.android.util.CodeRender
                                                .exitBitmap(
                                                    bmp, generatedFormat, saveSize,
                                                    barcodeHeight, caption
                                                )
                                        , lang)
                                    ) {
                                        scope.launch {
                                            snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shape = MaterialTheme.shapes.extraLarge
                            ) { Text(tr("分享", lang)) }
                        }
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                val bmp = generatedBitmap ?: return@FilledTonalButton
                                val toPrint = com.tuxunqr.android.util.CodeRender
                                    .exitBitmap(
                                        bmp, generatedFormat, saveSize, barcodeHeight
                                    )
                                if (!com.tuxunqr.android.util.CodePrint.print(context, toPrint, lang)) {
                                    scope.launch {
                                        snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) { Text(tr("打印", lang)) }
                    }
                }

                val planned = batchResults
                if (planned != null) {
                    Spacer(Modifier.height(24.dp))
                    // Render this batch in the format it was planned
                    // with (v1.0.93 snapshot), never the dropdown's
                    // current value. The fallback only covers the
                    // theoretical null; snapshot and results are born
                    // and cleared together.
                    val resultFormat = batchResultFormat
                        ?: if (type == CreateType.TEXT) "QR_CODE" else barcodeFormat
                    val okCount = planned.count {
                        it is com.tuxunqr.android.qr.BatchGenerateLogic.Planned.Ok
                    }
                    // Render the batch once, here (v1.0.159): the
                    // cards, save-all and share-all all read from
                    // this one list. Before, each card rendered its
                    // own preview and save-all / share-all encoded
                    // every item again from scratch — a measured
                    // extra full render pass per action (batch-52
                    // bench: one pass over 20 mixed codes ≈ 23 ms
                    // of pure encode+pixel work on a desktop JVM).
                    // Same inputs as the cards used, so the bitmaps
                    // — and therefore every saved/shared file — are
                    // the very same objects as before.
                    val batchBitmaps = remember(
                        planned, resultFormat, ecChoice, barcodeHeight
                    ) {
                        planned.map { item ->
                            if (item is com.tuxunqr.android.qr
                                    .BatchGenerateLogic.Planned.Ok
                            ) {
                                renderCodeBitmap(
                                    item.payload, resultFormat,
                                    ecLevelOf(ecChoice), barcodeHeight
                                )
                            } else {
                                null
                            }
                        }
                    }
                    Text(
                        tr("生成了 %s 個", lang).format(okCount) +
                            if (okCount < planned.size) tr("，%s 行沒生成", lang).format(planned.size - okCount) else "",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    SaveSizeRow(saveSize = saveSize, onSelect = { saveSize = it })
                    if (com.tuxunqr.android.qr.ImageSizeLogic.isOneDimensional(resultFormat)) {
                        Spacer(Modifier.height(12.dp))
                        BarcodeHeightRow(
                            tier = barcodeHeight,
                            onSelect = { barcodeHeight = it }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            val format = resultFormat
                            savingAll = true
                            scope.launch {
                                val message = kotlinx.coroutines.withContext(
                                    kotlinx.coroutines.Dispatchers.IO
                                ) {
                                    var saved = 0
                                    var failed = 0
                                    var index = 0
                                    val now = System.currentTimeMillis()
                                    planned.forEachIndexed { planIndex, item ->
                                        if (item !is com.tuxunqr.android.qr
                                                .BatchGenerateLogic.Planned.Ok
                                        ) {
                                            return@forEachIndexed
                                        }
                                        // The batch's one render
                                        // pass (v1.0.159), not a
                                        // fresh encode per item.
                                        val bmp = batchBitmaps[planIndex]
                                        val ok = bmp != null && Actions
                                            .saveBitmapToDownloads(
                                                context,
                                                com.tuxunqr.android.util.CodeRender
                                                    .exitBitmap(
                                                        bmp, format, saveSize,
                                                        barcodeHeight
                                                    ),
                                                FileNames.codeImageFileName(now, index)
                                            , lang) is Actions.SaveImageResult.Ok
                                        if (ok) saved++ else failed++
                                        index++
                                    }
                                    if (failed == 0) {
                                        tr("已全部保存到下載目錄，共 %s 張", lang).format(saved)
                                    } else {
                                        tr("保存完成：成功 %s 張，失敗 %s 張", lang).format(saved, failed)
                                    }
                                }
                                savingAll = false
                                snackbar.showSnackbar(message)
                            }
                        },
                        enabled = okCount > 0 && !savingAll,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(if (savingAll) tr("正在保存…", lang) else tr("全部保存到下載", lang))
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            val format = resultFormat
                            sharingAll = true
                            scope.launch {
                                // Same exit channel as save-all
                                // (the batch's one render pass +
                                // exitBitmap, v1.0.159); batch images
                                // carry no caption, same as batch saves.
                                // All-or-nothing exactly as before: a
                                // single failed render fails the share.
                                val shared = kotlinx.coroutines.withContext(
                                    kotlinx.coroutines.Dispatchers.IO
                                ) {
                                    val rendered = planned.mapIndexedNotNull { index, item ->
                                        if (item is com.tuxunqr.android.qr
                                                .BatchGenerateLogic.Planned.Ok
                                        ) {
                                            batchBitmaps[index]
                                        } else {
                                            null
                                        }
                                    }
                                    rendered.size == okCount &&
                                        Actions.shareBitmaps(
                                            context,
                                            rendered.map { bmp ->
                                                com.tuxunqr.android.util.CodeRender
                                                    .exitBitmap(
                                                        bmp, format, saveSize,
                                                        barcodeHeight
                                                    )
                                            }
                                        , lang)
                                }
                                sharingAll = false
                                if (!shared) {
                                    snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                }
                            }
                        },
                        enabled = com.tuxunqr.android.qr.BatchShareLogic
                            .canShare(okCount) && !sharingAll && !savingAll,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(if (sharingAll) tr("正在準備…", lang) else tr("分享全部", lang))
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        planned.forEachIndexed { index, item ->
                            BatchResultCard(
                                item = item,
                                bitmap = batchBitmaps[index],
                                format = resultFormat,
                                saveSize = saveSize,
                                barcodeHeight = barcodeHeight
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                if (com.tuxunqr.android.qr.LayoutLogic.isWide(maxWidth.value.toInt())) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.weight(1.1f).fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Top
                        ) { formSection() }
                        Column(
                            modifier = Modifier.weight(0.9f).fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Top
                        ) { previewSection() }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp)
                    ) {
                        formSection()
                        previewSection()
                    }
                }
            }
        }
    }

    /**
     * New create page (v1.0.271, Material 3 Expressive 1.5.0):
     * the same order and content the user fixed — eleven form
     * types, format dropdown, single preview, barcode height
     * tiers, batch generation, drafts / templates and the
     * three encrypted forms — redrawn under
     * MaterialExpressiveTheme with the expressive motion scheme,
     * emphasised titles, extra-large card shapes and a
     * staggered entrance. The colour scheme is the app's own
     * current four-theme palette, passed straight through.
     */
    @Composable
    fun ExpressiveCreateLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(
                topBar = { BackTopBar(tr("製作QR", lang), onBack, expressive = true) },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                // The page body is built as two sections so wide windows
                // can split them into two columns (form left, preview
                // right); narrow windows stack them in one scrolling
                // column, in the original order, unchanged.
                val formSection: @Composable () -> Unit = {
                    // Type row order is fixed when the page opens: types
                    // used most recently come first (v1.0.63), the rest
                    // keep the enum order. Recording a use never reshuffles
                    // the row under the user's finger — the new order
                    // applies on the next visit.
                    val orderedCreateTypes = remember(recentTypeKeys) {
                        com.tuxunqr.android.qr.RecentCreateTypes.orderedTypes(
                            CreateType.entries.map { it.name }, recentTypeKeys
                        ).map { CreateType.valueOf(it) }
                    }
                    ExpressiveCreateEnter(0) {
                        Column {
                            Text(
                                tr("內容", lang),
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(orderedCreateTypes) { item ->
                                    FilterChip(
                                        selected = type == item,
                                        onClick = {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            type = item
                                            generatedPayload = null
                                            formError = null
                                            clearBatchResults()
                                        },
                                        label = { Text(item.displayName(lang)) }
                                    )
                                }
                            }
                        }
                    }
                    ExpressiveCreateEnter(1) {
                        if (batchSupported) {
                            Column {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr("批量生成", lang), style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            tr("每行一個內容，一次生成多個", lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = batchMode,
                                        // Accessibility (v1.0.219): this row is not
                                        // clickable, so an unnamed switch would
                                        // announce bare "switch" — name it like the
                                        // v1.0.118 switches.
                                        modifier = Modifier.semantics {
                                            contentDescription = tr("批量生成", lang)
                                        },
                                        onCheckedChange = {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            batchMode = it
                                            clearBatchResults()
                                            formError = null
                                        }
                                    )
                                }
                            }
                        }
                    }
                    ExpressiveCreateEnter(2) {
                        if (batchMode && batchSupported) {
                            Column {
                                Spacer(Modifier.height(12.dp))
                                FilledTonalButton(
                                    shapes = ButtonDefaults.shapes(),
                                    onClick = {
                                        com.tuxunqr.android.util.Feedback.lightTap(context)
                                        batchImportLauncher.launch(arrayOf("text/plain"))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(tr("從文件導入", lang)) }
                            }
                        }
                    }
                    ExpressiveCreateEnter(3) {
                        Column {
                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("常用模板", lang), style = MaterialTheme.typography.titleSmallEmphasized)
                                Spacer(Modifier.weight(1f))
                                androidx.compose.material3.TextButton(
                                    shapes = ButtonDefaults.shapes(),
                                    onClick = {
                                        // The encrypted type never templates
                                        // (v1.0.107): its fields are not in the
                                        // draft at all, so a saved template would
                                        // restore an empty form and lie about it.
                                        if (type == CreateType.SECRET) {
                                            scope.launch {
                                                snackbar.showSnackbar(
                                                    tr("加密文字不存模板：內容和密碼都不落盤", lang)
                                                )
                                            }
                                        } else {
                                            onSaveTemplate(snapshotDraft())
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已存為模板", lang))
                                            }
                                        }
                                    }
                                ) { Text(tr("存為模板", lang)) }
                            }
                            if (templates.isEmpty()) {
                                Text(
                                    tr("把常做的內容存成模板，下次點一下就填好整張表單。", lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(templates, key = { it.id }) { template ->
                                        Card(
                                            onClick = {
                                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                                applyDraft(template.draft)
                                                scope.launch {
                                                    snackbar.showSnackbar(tr("已套用模板「%s」", lang).format(template.name))
                                                }
                                            },
                                            shape = MaterialTheme.shapes.extraLarge,
                                            colors = CardDefaults.cardColors(
                                                containerColor =
                                                    MaterialTheme.colorScheme.surfaceContainerLow
                                            )
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    template.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.padding(
                                                        start = 12.dp, top = 8.dp, bottom = 8.dp
                                                    )
                                                )
                                                androidx.compose.material3.IconButton(
                                                    onClick = {
                                                        com.tuxunqr.android.util.Feedback.lightTap(context)
                                                        onDeleteTemplate(template.id)
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    androidx.compose.material3.Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription = tr("刪除模板「%s」", lang).format(template.name),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    ExpressiveCreateEnter(4) {
                        Column {
                            Text(
                                type.displayName(lang),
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
                                Column(modifier = Modifier.padding(16.dp)) {
                                AnimatedContent(
                                    targetState = type,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "createForm"
                                ) { current ->
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        when (current) {
                                            CreateType.TEXT -> {
                                                Field(
                                                    value = text,
                                                    onValueChange = { text = it; clearBatchResults() },
                                                    label = if (batchMode) tr("文字內容（一行一個）", lang) else tr("文字內容", lang),
                                                    multiLine = true
                                                )
                                            }
                                            CreateType.URL -> {
                                                Field(value = url, onValueChange = { url = it }, label = tr("網址（可不寫 https://）", lang))
                                                formHints.filter { it.field == "url" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                            }
                                            CreateType.WIFI -> {
                                                Field(value = ssid, onValueChange = { ssid = it }, label = tr("WiFi 名稱（SSID）", lang))
                                                Field(value = wifiPassword, onValueChange = { wifiPassword = it }, label = tr("WiFi 密碼", lang))
                                                SecurityDropdown(selected = wifiSecurity, onSelect = { wifiSecurity = it })
                                                formHints.filter { it.field == "wifiPassword" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                                FormSwitchRow(
                                                    label = tr("隱藏網絡", lang),
                                                    description = tr("這個 WiFi 沒有廣播自己的名字時打開，掃碼的手機才能直接連上", lang),
                                                    checked = wifiHidden,
                                                    onCheckedChange = { wifiHidden = it }
                                                )
                                            }
                                            CreateType.CONTACT -> {
                                                Field(value = name, onValueChange = { name = it }, label = tr("姓名", lang))
                                                Field(value = phone, onValueChange = { phone = it }, label = tr("電話（可選）", lang))
                                                formHints.filter { it.field == "phone" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                                Field(value = phone2, onValueChange = { phone2 = it }, label = tr("第二個電話（可選）", lang))
                                                Field(value = email, onValueChange = { email = it }, label = tr("郵箱（可選）", lang))
                                                formHints.filter { it.field == "email" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                                Field(value = org, onValueChange = { org = it }, label = tr("公司（可選）", lang))
                                                Field(value = contactAddress, onValueChange = { contactAddress = it }, label = tr("地址（可選）", lang))
                                                Field(value = contactUrl, onValueChange = { contactUrl = it }, label = tr("網址（可選）", lang))
                                                Field(value = contactNote, onValueChange = { contactNote = it }, label = tr("備註（可選）", lang), multiLine = true)
                                            }
                                            CreateType.PHONE -> {
                                                Field(value = telNumber, onValueChange = { telNumber = it }, label = tr("電話號碼", lang))
                                                formHints.filter { it.field == "telNumber" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                            }
                                            CreateType.EMAIL -> {
                                                Field(value = mailAddress, onValueChange = { mailAddress = it }, label = tr("郵箱地址", lang))
                                                formHints.filter { it.field == "mailAddress" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                                Field(value = mailSubject, onValueChange = { mailSubject = it }, label = tr("主題（可選）", lang))
                                                Field(value = mailBody, onValueChange = { mailBody = it }, label = tr("正文（可選）", lang), multiLine = true)
                                            }
                                            CreateType.SMS -> {
                                                Field(value = smsNumber, onValueChange = { smsNumber = it }, label = tr("手機號碼", lang))
                                                formHints.filter { it.field == "smsNumber" }.forEach {
                                                    ValidationHintLine(it)
                                                }
                                                Field(value = smsBody, onValueChange = { smsBody = it }, label = tr("短信內容（可選）", lang), multiLine = true)
                                            }
                                            CreateType.LOCATION -> {
                                                Field(value = latitude, onValueChange = { latitude = it }, label = tr("緯度（例如 31.2304）", lang))
                                                Field(value = longitude, onValueChange = { longitude = it }, label = tr("經度（例如 121.4737）", lang))
                                                Field(value = geoQuery, onValueChange = { geoQuery = it }, label = tr("地點名稱（可選）", lang))
                                                if (locationError != null) {
                                                    Text(
                                                        locationError!!,
                                                        color = MaterialTheme.colorScheme.error,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                            }
                                            CreateType.EVENT -> {
                                                Field(value = eventTitle, onValueChange = { eventTitle = it }, label = tr("標題", lang))
                                                FormSwitchRow(
                                                    label = tr("全天事件", lang),
                                                    description = tr("只按日期算，不帶具體時間；結束日期就是最後一天", lang),
                                                    checked = eventAllDay,
                                                    onCheckedChange = { eventAllDay = it }
                                                )
                                                Field(value = eventStart, onValueChange = { eventStart = it }, label = if (eventAllDay) tr("開始日期（2026-12-01 00:00）", lang) else tr("開始時間（2026-12-01 10:00）", lang))
                                                Field(value = eventEnd, onValueChange = { eventEnd = it }, label = if (eventAllDay) tr("結束日期（可選，不填就是當天一天）", lang) else tr("結束時間（可選，不填按 1 小時算）", lang))
                                                Field(value = eventLocation, onValueChange = { eventLocation = it }, label = tr("地點（可選）", lang))
                                                Field(value = eventDescription, onValueChange = { eventDescription = it }, label = tr("備註（可選）", lang), multiLine = true)
                                                if (eventError != null) {
                                                    Text(
                                                        eventError!!,
                                                        color = MaterialTheme.colorScheme.error,
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }
                                            }
                                            CreateType.SECRET -> {
                                                Field(
                                                    value = secretText,
                                                    onValueChange = { secretText = it },
                                                    label = if (secretFormNoise &&
                                                        !secretNoiseEncrypt
                                                    ) {
                                                        tr("要藏起來的內容", lang)
                                                    } else {
                                                        tr("要加密的內容", lang)
                                                    },
                                                    multiLine = true
                                                )
                                                Row(
                                                    horizontalArrangement =
                                                        Arrangement.spacedBy(8.dp)
                                                ) {
                                                    FilterChip(
                                                        selected = !secretFormNoise,
                                                        onClick = {
                                                            com.tuxunqr.android.util
                                                                .Feedback.lightTap(context)
                                                            secretFormNoise = false
                                                        },
                                                        label = { Text(tr("普通 QR", lang)) }
                                                    )
                                                    FilterChip(
                                                        selected = secretFormNoise,
                                                        onClick = {
                                                            com.tuxunqr.android.util
                                                                .Feedback.lightTap(context)
                                                            secretFormNoise = true
                                                        },
                                                        label = { Text(tr("噪點碼", lang)) }
                                                    )
                                                }
                                                if (secretFormNoise) {
                                                    Row(
                                                        verticalAlignment =
                                                            Alignment.CenterVertically
                                                    ) {
                                                        Switch(
                                                            checked = secretNoiseEncrypt,
                                                            onCheckedChange = {
                                                                com.tuxunqr.android.util
                                                                    .Feedback.lightTap(context)
                                                                secretNoiseEncrypt = it
                                                            },
                                                            modifier = Modifier.semantics {
                                                                contentDescription =
                                                                    tr("加密（需要密碼）", lang)
                                                            }
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            tr("加密（需要密碼）", lang),
                                                            style = MaterialTheme.typography
                                                                .bodyMedium
                                                        )
                                                    }
                                                }
                                                if (!secretFormNoise || secretNoiseEncrypt) {
                                                    Field(
                                                        value = secretPassword,
                                                        onValueChange = {
                                                            secretPassword = it
                                                        },
                                                        label = tr("密碼", lang)
                                                    )
                                                }
                                                Text(
                                                    when {
                                                        !secretFormNoise ->
                                                            tr("生成的是普通 QR：任何 App ", lang) +
                                                                tr("都能掃，但看到的只是", lang) +
                                                                tr("一串密文，只有知道密碼", lang) +
                                                                tr("的人能解開。密碼和內容", lang) +
                                                                tr("不會存進草稿或模板。", lang)
                                                        secretNoiseEncrypt ->
                                                            tr("噪點碼沒有定位角，整幅是", lang) +
                                                                tr("噪點樣方塊：別的掃碼 ", lang) +
                                                                tr("App 認不出這是碼，只有", lang) +
                                                                tr("本 App 能讀，讀出後一樣", lang) +
                                                                tr("要輸密碼。噪點碼裝得下", lang) +
                                                                tr("的內容不多（最多約 ", lang) +
                                                                tr("244 個英文字節的明文）。", lang)
                                                        else ->
                                                            tr("噪點碼不加密只有偽裝、", lang) +
                                                                tr("沒有真加密：拿到本 ", lang) +
                                                                tr("App 的人掃了就能直接", lang) +
                                                                tr("看內容，別拿它當保險箱。", lang)
                                                    },
                                                    color = MaterialTheme.colorScheme
                                                        .onSurfaceVariant,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            CreateType.BARCODE -> {
                                                BarcodeFormatDropdown(
                                                    selected = barcodeFormat,
                                                    onSelect = {
                                                        barcodeFormat = it
                                                        // In batch mode the old plan belongs
                                                        // to the old format — clear it, same
                                                        // rule as editing the input (v1.0.93).
                                                        if (batchMode) clearBatchResults()
                                                    }
                                                )
                                                Field(
                                                    value = barcodeInput,
                                                    onValueChange = { barcodeInput = it; clearBatchResults() },
                                                    label = if (batchMode) tr("條碼內容（一行一個）", lang) else tr("條碼內容", lang),
                                                    multiLine = batchMode
                                                )
                                                if (!batchMode) {
                                                    when (val v = barcodeValidation) {
                                                        is BarcodeValidation.Error -> Text(
                                                            v.message,
                                                            color = MaterialTheme.colorScheme.error,
                                                            style = MaterialTheme.typography.bodyMedium
                                                        )
                                                        is BarcodeValidation.Ok -> if (v.value != barcodeInput.trim()) {
                                                            Text(
                                                                if (barcodeFormat == "CODABAR") {
                                                                    tr("將按 %s 生成（已自動補上起止符或轉大寫）", lang).format(v.value)
                                                                } else {
                                                                    tr("將按 %s 生成（已自動補校驗位或轉大寫）", lang).format(v.value)
                                                                },
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                style = MaterialTheme.typography.bodyMedium
                                                            )
                                                        }
                                                        null -> Unit
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }

                    ExpressiveCreateEnter(5) {
                        if (formError != null) {
                            Column {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    formError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    ExpressiveCreateEnter(6) {
                        if (capacityEstimate != null) {
                            val estimate = capacityEstimate
                            Column {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    when (estimate.status) {
                                        com.tuxunqr.android.qr.CapacityLogic.Status.OVER ->
                                            tr("內容超出這張碼的容量上限（最多約 ", lang) +
                                                "${com.tuxunqr.android.qr.CapacityLogic.maxBytes(ecChoice)}" +
                                                tr(" 字節），刪短一點再試", lang)
                                        com.tuxunqr.android.qr.CapacityLogic.Status.NEAR ->
                                            tr("內容約佔這張碼容量的 %s%%", lang).format(estimate.usagePercent) +
                                                tr("（%s 級糾錯），快到上限了", lang).format(ecChoice)
                                        else ->
                                            tr("內容約佔這張碼容量的 %s%%", lang).format(estimate.usagePercent) +
                                                tr("（%s 級糾錯）", lang).format(ecChoice)
                                    },
                                    color = when (estimate.status) {
                                        com.tuxunqr.android.qr.CapacityLogic.Status.OVER ->
                                            MaterialTheme.colorScheme.error
                                        com.tuxunqr.android.qr.CapacityLogic.Status.NEAR ->
                                            MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    ExpressiveCreateEnter(7) {
                        if (type == CreateType.BARCODE && !(batchMode && batchSupported) &&
                            barcodeInput.isNotBlank()
                        ) {
                            val limit = com.tuxunqr.android.qr.CapacityLogic
                                .barcodeLimit(barcodeFormat)
                            if (limit != null) {
                                Column {
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        tr("已填 %s", lang).format(com.tuxunqr.android.qr.CapacityLogic.barcodeCount(barcodeInput)) +
                                            tr(" 字，這種條碼上限 %s 字", lang).format(limit),
                                        color = if (barcodeOverLimit) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    // Fill-in example (v1.0.40): one tap fills this type's
                    // form with a ready-to-generate example through the
                    // same applyDraft channel templates use. The user's
                    // appearance picks stay untouched, and the snackbar's
                    // undo restores the form exactly as it was.
                    // No fill-in example for the encrypted type
                    // (v1.0.107): an example would need a preset password,
                    // which teaches exactly the wrong habit.
                    ExpressiveCreateEnter(8) {
                        if (!(batchMode && batchSupported) &&
                            type != CreateType.SECRET
                        ) {
                            Column {
                                Spacer(Modifier.height(16.dp))
                                FilledTonalButton(
                                    onClick = {
                                        com.tuxunqr.android.util.Feedback.lightTap(context)
                                        val before = snapshotDraft()
                                        val startMs = System.currentTimeMillis() +
                                            7L * 24 * 3_600_000L
                                        val example = com.tuxunqr.android.qr.CreateExamples
                                            .forType(
                                                type.name,
                                                com.tuxunqr.android.qr.EventTimeLogic
                                                    .format(startMs),
                                                com.tuxunqr.android.qr.EventTimeLogic
                                                    .format(
                                                        startMs +
                                                            com.tuxunqr.android.qr
                                                                .EventTimeLogic.ONE_HOUR_MS
                                                    ),
                                                lang
                                            )
                                        applyDraft(
                                            example.copy(
                                                fgChoice = fgChoice,
                                                ecChoice = ecChoice,
                                                centerIcon = centerIcon,
                                                saveSize = saveSize,
                                                batchMode = batchMode
                                            )
                                        )
                                        scope.launch {
                                            val result = snackbar.showSnackbar(
                                                message = tr("已填入範例，可以改成你自己的內容", lang),
                                                actionLabel = tr("撤銷", lang),
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                applyDraft(before)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) { Text(tr("填入範例", lang)) }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    val generateInteraction = remember { MutableInteractionSource() }
                    val generateScale = rememberCreateExpressivePressScale(generateInteraction)
                    ExpressiveCreateEnter(9) {
                        Button(
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                generate()
                            },
                            enabled = canGenerateWithCapacity,
                            interactionSource = generateInteraction,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                .graphicsLayer {
                                    scaleX = generateScale
                                    scaleY = generateScale
                                },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(
                                when {
                                    batchMode && batchSupported -> tr("批量生成", lang)
                                    type == CreateType.BARCODE -> tr("生成條碼", lang)
                                    else -> tr("生成 QR 碼", lang)
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                }

                val previewSection: @Composable () -> Unit = {
                    ExpressiveCreateEnter(10) {
                        AnimatedVisibility(
                            visible = generatedBitmap != null,
                            enter = scaleIn(initialScale = 0.85f) + fadeIn()
                        ) {
                            Column {
                                Spacer(Modifier.height(16.dp))
                                if (generatedFormat == "QR_CODE") {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.extraLarge,
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            QrAppearanceOptions(
                                                fgChoice = fgChoice,
                                                onFgChoice = { fgChoice = it },
                                                ecChoice = ecChoice,
                                                onEcChoice = { ecChoice = it },
                                                centerIcon = centerIcon,
                                                onCenterIcon = { centerIcon = it },
                                                expressive = true
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                }
                                ZoomableCodeCard(
                                    bitmap = generatedBitmap,
                                    wide = com.tuxunqr.android.qr.ImageSizeLogic
                                        .isOneDimensional(generatedFormat)
                                )
                                Spacer(Modifier.height(16.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SaveSizeRow(saveSize = saveSize, onSelect = { saveSize = it }, expressive = true)
                                        if (com.tuxunqr.android.qr.ImageSizeLogic
                                                .isOneDimensional(generatedFormat)
                                        ) {
                                            BarcodeHeightRow(
                                                tier = barcodeHeight,
                                                onSelect = { barcodeHeight = it }, expressive = true
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = caption,
                                    onValueChange = { caption = it },
                                    label = { Text(tr("圖片標題（可選）", lang)) },
                                    supportingText = { Text(tr("保存或分享時印在碼圖下方，留空就是純碼圖", lang)) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FilledTonalButton(
                                        onClick = {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            val bmp = generatedBitmap ?: return@FilledTonalButton
                                            val fileName = FileNames.codeImageFileName(System.currentTimeMillis())
                                            when (val result = Actions.saveBitmapToDownloads(
                                                context,
                                                com.tuxunqr.android.util.CodeRender.exitBitmap(
                                                    bmp, generatedFormat, saveSize,
                                                    barcodeHeight, caption
                                                ),
                                                fileName
                                            , lang)) {
                                                is Actions.SaveImageResult.Ok ->
                                                    scope.launch {
                                                        snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                                    }
                                                is Actions.SaveImageResult.Failed ->
                                                    scope.launch {
                                                        com.tuxunqr.android.util.Feedback.error(context)
                                                        snackbar.showSnackbar(result.reason)
                                                    }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                        shapes = ButtonDefaults.shapes()
                                    ) { Text(tr("保存到下載", lang)) }
                                    FilledTonalButton(
                                        onClick = {
                                            com.tuxunqr.android.util.Feedback.lightTap(context)
                                            val bmp = generatedBitmap
                                                ?: return@FilledTonalButton
                                            if (!Actions.shareBitmap(
                                                    context,
                                                    com.tuxunqr.android.util.CodeRender
                                                        .exitBitmap(
                                                            bmp, generatedFormat, saveSize,
                                                            barcodeHeight, caption
                                                        )
                                                , lang)
                                            ) {
                                                scope.launch {
                                                    snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                        shapes = ButtonDefaults.shapes()
                                    ) { Text(tr("分享", lang)) }
                                }
                                Spacer(Modifier.height(12.dp))
                                FilledTonalButton(
                                    onClick = {
                                        com.tuxunqr.android.util.Feedback.lightTap(context)
                                        val bmp = generatedBitmap ?: return@FilledTonalButton
                                        val toPrint = com.tuxunqr.android.util.CodeRender
                                            .exitBitmap(
                                                bmp, generatedFormat, saveSize, barcodeHeight
                                            )
                                        if (!com.tuxunqr.android.util.CodePrint.print(context, toPrint, lang)) {
                                            scope.launch {
                                                snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) { Text(tr("打印", lang)) }
                            }
                        }
                    }

                    val planned = batchResults
                    ExpressiveCreateEnter(11) {
                        if (planned != null) {
                            // Render this batch in the format it was planned
                            // with (v1.0.93 snapshot), never the dropdown's
                            // current value. The fallback only covers the
                            // theoretical null; snapshot and results are born
                            // and cleared together.
                            val resultFormat = batchResultFormat
                                ?: if (type == CreateType.TEXT) "QR_CODE" else barcodeFormat
                            val okCount = planned.count {
                                it is com.tuxunqr.android.qr.BatchGenerateLogic.Planned.Ok
                            }
                            // Render the batch once, here (v1.0.159): the
                            // cards, save-all and share-all all read from
                            // this one list. Before, each card rendered its
                            // own preview and save-all / share-all encoded
                            // every item again from scratch — a measured
                            // extra full render pass per action (batch-52
                            // bench: one pass over 20 mixed codes ≈ 23 ms
                            // of pure encode+pixel work on a desktop JVM).
                            // Same inputs as the cards used, so the bitmaps
                            // — and therefore every saved/shared file — are
                            // the very same objects as before.
                            val batchBitmaps = remember(
                                planned, resultFormat, ecChoice, barcodeHeight
                            ) {
                                planned.map { item ->
                                    if (item is com.tuxunqr.android.qr
                                            .BatchGenerateLogic.Planned.Ok
                                    ) {
                                        renderCodeBitmap(
                                            item.payload, resultFormat,
                                            ecLevelOf(ecChoice), barcodeHeight
                                        )
                                    } else {
                                        null
                                    }
                                }
                            }
                            Column {
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    tr("生成了 %s 個", lang).format(okCount) +
                                        if (okCount < planned.size) tr("，%s 行沒生成", lang).format(planned.size - okCount) else "",
                                    style = MaterialTheme.typography.titleMediumEmphasized
                                )
                                Spacer(Modifier.height(12.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SaveSizeRow(saveSize = saveSize, onSelect = { saveSize = it }, expressive = true)
                                        if (com.tuxunqr.android.qr.ImageSizeLogic.isOneDimensional(resultFormat)) {
                                            BarcodeHeightRow(
                                                tier = barcodeHeight,
                                                onSelect = { barcodeHeight = it }, expressive = true
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        com.tuxunqr.android.util.Feedback.lightTap(context)
                                        val format = resultFormat
                                        savingAll = true
                                        scope.launch {
                                            val message = kotlinx.coroutines.withContext(
                                                kotlinx.coroutines.Dispatchers.IO
                                            ) {
                                                var saved = 0
                                                var failed = 0
                                                var index = 0
                                                val now = System.currentTimeMillis()
                                                planned.forEachIndexed { planIndex, item ->
                                                    if (item !is com.tuxunqr.android.qr
                                                            .BatchGenerateLogic.Planned.Ok
                                                    ) {
                                                        return@forEachIndexed
                                                    }
                                                    // The batch's one render
                                                    // pass (v1.0.159), not a
                                                    // fresh encode per item.
                                                    val bmp = batchBitmaps[planIndex]
                                                    val ok = bmp != null && Actions
                                                        .saveBitmapToDownloads(
                                                            context,
                                                            com.tuxunqr.android.util.CodeRender
                                                                .exitBitmap(
                                                                    bmp, format, saveSize,
                                                                    barcodeHeight
                                                                ),
                                                            FileNames.codeImageFileName(now, index)
                                                        , lang) is Actions.SaveImageResult.Ok
                                                    if (ok) saved++ else failed++
                                                    index++
                                                }
                                                if (failed == 0) {
                                                    tr("已全部保存到下載目錄，共 %s 張", lang).format(saved)
                                                } else {
                                                    tr("保存完成：成功 %s 張，失敗 %s 張", lang).format(saved, failed)
                                                }
                                            }
                                            savingAll = false
                                            snackbar.showSnackbar(message)
                                        }
                                    },
                                    enabled = okCount > 0 && !savingAll,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text(if (savingAll) tr("正在保存…", lang) else tr("全部保存到下載", lang))
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        com.tuxunqr.android.util.Feedback.lightTap(context)
                                        val format = resultFormat
                                        sharingAll = true
                                        scope.launch {
                                            // Same exit channel as save-all
                                            // (the batch's one render pass +
                                            // exitBitmap, v1.0.159); batch images
                                            // carry no caption, same as batch saves.
                                            // All-or-nothing exactly as before: a
                                            // single failed render fails the share.
                                            val shared = kotlinx.coroutines.withContext(
                                                kotlinx.coroutines.Dispatchers.IO
                                            ) {
                                                val rendered = planned.mapIndexedNotNull { index, item ->
                                                    if (item is com.tuxunqr.android.qr
                                                            .BatchGenerateLogic.Planned.Ok
                                                    ) {
                                                        batchBitmaps[index]
                                                    } else {
                                                        null
                                                    }
                                                }
                                                rendered.size == okCount &&
                                                    Actions.shareBitmaps(
                                                        context,
                                                        rendered.map { bmp ->
                                                            com.tuxunqr.android.util.CodeRender
                                                                .exitBitmap(
                                                                    bmp, format, saveSize,
                                                                    barcodeHeight
                                                                )
                                                        }
                                                    , lang)
                                            }
                                            sharingAll = false
                                            if (!shared) {
                                                snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                            }
                                        }
                                    },
                                    enabled = com.tuxunqr.android.qr.BatchShareLogic
                                        .canShare(okCount) && !sharingAll && !savingAll,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text(if (sharingAll) tr("正在準備…", lang) else tr("分享全部", lang))
                                }
                                Spacer(Modifier.height(16.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    planned.forEachIndexed { index, item ->
                                        BatchResultCard(
                                            item = item,
                                            bitmap = batchBitmaps[index],
                                            format = resultFormat,
                                            saveSize = saveSize,
                                            barcodeHeight = barcodeHeight, expressive = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) {
                    if (com.tuxunqr.android.qr.LayoutLogic.isWide(maxWidth.value.toInt())) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.weight(1.1f).fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.Top
                            ) { formSection() }
                            Column(
                                modifier = Modifier.weight(0.9f).fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.Top
                            ) { previewSection() }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp)
                        ) {
                            formSection()
                            previewSection()
                        }
                    }
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveCreateLayout()
    } else {
        ClassicCreateLayout()
    }
}

/**
 * Expressive press scale (v1.0.299, Beta sample): 0.97 with an
 * expressive spring, used only by the new create layout's generate
 * button. The shared rememberPressScale stays 0.98 for the classic
 * layout and every other page — the expressive button was the one
 * place still on the shared 0.98, and the v1.0.290 design card
 * recorded it as 0.97 by mistake (both layouts measured 0.98).
 */
@Composable
private fun rememberCreateExpressivePressScale(
    interactionSource: MutableInteractionSource
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "createExpressivePressScale"
    )
    return scale
}

/**
 * Staggered entrance for one create block (v1.0.271, reworked
 * v1.0.279 for the collapse): same look as before — fade in plus
 * a short rise, 300ms, 60ms more delay per block, runs once when
 * the create page opens — but collapse-proof. The v1.0.271 version
 * drove the entrance through AnimatedVisibility +
 * MutableTransitionState, which folds to zero height after a state
 * change (.274 theme-page lesson, .275 fix). This version lays the
 * content out at full size always and only animates drawing: an
 * Animatable progress drives alpha and a graphicsLayer rise, so
 * even if the animation re-runs the layout can only fade in again,
 * never collapse.
 */
@Composable
private fun ExpressiveCreateEnter(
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

/** Render one payload to a bitmap; delegates to the shared CodeRender. */
private fun renderCodeBitmap(
    payload: String,
    format: String,
    ecLevel: ErrorCorrectionLevel,
    heightTier: String = com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_HEIGHT_TIER
): Bitmap? = com.tuxunqr.android.util.CodeRender.render(
    payload, format, ecLevel, heightTier
)

/** Save-size chip row shared by the single and batch result areas. */
@Composable
private fun SaveSizeRow(saveSize: Int, onSelect: (Int) -> Unit, expressive: Boolean = false) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("保存尺寸（像素）", lang), style = if (expressive) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(com.tuxunqr.android.qr.ImageSizeLogic.CHOICES) { choice ->
                FilterChip(
                    selected = saveSize == choice,
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onSelect(choice)
                    },
                    label = { Text("$choice") }
                )
            }
        }
    }
}

/**
 * Barcode height tier row (v1.0.90), shown wherever a 1D barcode
 * image is produced. Internal so the QrView in this file and the
 * result page's same-code card share the exact same row.
 */
@Composable
internal fun BarcodeHeightRow(tier: String, onSelect: (String) -> Unit, expressive: Boolean = false) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val labels = listOf(
        com.tuxunqr.android.qr.ImageSizeLogic.HEIGHT_SHORT to tr("矮", lang),
        com.tuxunqr.android.qr.ImageSizeLogic.HEIGHT_STANDARD to tr("標準", lang),
        com.tuxunqr.android.qr.ImageSizeLogic.HEIGHT_TALL to tr("高", lang)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("條碼高度", lang), style = if (expressive) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(labels) { (value, label) ->
                FilterChip(
                    selected = tier == value,
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onSelect(value)
                    },
                    label = { Text(label) }
                )
            }
        }
    }
}

/** One batch result: its code image plus save/share, or the error why not. */
@Composable
private fun BatchResultCard(
    item: com.tuxunqr.android.qr.BatchGenerateLogic.Planned,
    /** The batch section's one render of this item (v1.0.159);
     *  null for failed lines and failed renders. */
    bitmap: Bitmap?,
    format: String,
    saveSize: Int = 1024,
    barcodeHeight: String =
        com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_HEIGHT_TIER,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    when (item) {
        is com.tuxunqr.android.qr.BatchGenerateLogic.Planned.Failed -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(item.line, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        item.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        is com.tuxunqr.android.qr.BatchGenerateLogic.Planned.Ok -> {
            val isBarcode = format != "QR_CODE"
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = if (expressive) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ZoomableCodeCard(bitmap = bitmap, wide = isBarcode)
                    Spacer(Modifier.height(8.dp))
                    Text(item.payload, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (expressive) {
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = bitmap ?: return@FilledTonalButton
                                    val fileName = FileNames.codeImageFileName(
                                        System.currentTimeMillis()
                                    )
                                    when (
                                        val result = Actions.saveBitmapToDownloads(
                                            context,
                                            com.tuxunqr.android.util.CodeRender
                                                .exitBitmap(
                                                    bmp, format, saveSize,
                                                    barcodeHeight
                                                ),
                                            fileName
                                        , lang)
                                    ) {
                                        is Actions.SaveImageResult.Ok ->
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                            }
                                        is Actions.SaveImageResult.Failed ->
                                            scope.launch {
                                                com.tuxunqr.android.util.Feedback.error(context)
                                                snackbar.showSnackbar(result.reason)
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shapes = ButtonDefaults.shapes()
                            ) { Text(tr("保存到下載", lang)) }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = bitmap ?: return@FilledTonalButton
                                    val fileName = FileNames.codeImageFileName(
                                        System.currentTimeMillis()
                                    )
                                    when (
                                        val result = Actions.saveBitmapToDownloads(
                                            context,
                                            com.tuxunqr.android.util.CodeRender
                                                .exitBitmap(
                                                    bmp, format, saveSize,
                                                    barcodeHeight
                                                ),
                                            fileName
                                        , lang)
                                    ) {
                                        is Actions.SaveImageResult.Ok ->
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                            }
                                        is Actions.SaveImageResult.Failed ->
                                            scope.launch {
                                                com.tuxunqr.android.util.Feedback.error(context)
                                                snackbar.showSnackbar(result.reason)
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.extraLarge
                            ) { Text(tr("保存到下載", lang)) }
                        }
                        if (expressive) {
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = bitmap ?: return@FilledTonalButton
                                    if (!Actions.shareBitmap(
                                            context,
                                            com.tuxunqr.android.util.CodeRender
                                                .exitBitmap(
                                                    bmp, format, saveSize,
                                                    barcodeHeight
                                                )
                                        , lang)
                                    ) {
                                        scope.launch {
                                            snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shapes = ButtonDefaults.shapes()
                            ) { Text(tr("分享", lang)) }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = bitmap ?: return@FilledTonalButton
                                    if (!Actions.shareBitmap(
                                            context,
                                            com.tuxunqr.android.util.CodeRender
                                                .exitBitmap(
                                                    bmp, format, saveSize,
                                                    barcodeHeight
                                                )
                                        , lang)
                                    ) {
                                        scope.launch {
                                            snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.extraLarge
                            ) { Text(tr("分享", lang)) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (expressive) {
                        FilledTonalButton(
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                val bmp = bitmap ?: return@FilledTonalButton
                                if (!com.tuxunqr.android.util.CodePrint.print(
                                        context,
                                        com.tuxunqr.android.util.CodeRender
                                            .exitBitmap(
                                                bmp, format, saveSize,
                                                barcodeHeight
                                            )
                                    , lang)
                                ) {
                                    scope.launch {
                                        snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shapes = ButtonDefaults.shapes()
                        ) { Text(tr("打印", lang)) }
                    } else {
                        FilledTonalButton(
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                val bmp = bitmap ?: return@FilledTonalButton
                                if (!com.tuxunqr.android.util.CodePrint.print(
                                        context,
                                        com.tuxunqr.android.util.CodeRender
                                            .exitBitmap(
                                                bmp, format, saveSize,
                                                barcodeHeight
                                            )
                                    , lang)
                                ) {
                                    scope.launch {
                                        snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) { Text(tr("打印", lang)) }
                    }
                    SnackbarHost(snackbar)
                }
            }
        }
    }
}

private fun colorToArgbInt(color: Color): Int {
    return android.graphics.Color.argb(
        (color.alpha * 255).toInt(),
        (color.red * 255).toInt(),
        (color.green * 255).toInt(),
        (color.blue * 255).toInt()
    )
}

@Composable
private fun QrAppearanceOptions(
    fgChoice: String,
    onFgChoice: (String) -> Unit,
    ecChoice: String,
    onEcChoice: (String) -> Unit,
    centerIcon: Boolean,
    onCenterIcon: (Boolean) -> Unit,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(tr("顏色", lang), style = if (expressive) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FG_CHOICES) { choice ->
                FilterChip(
                    selected = fgChoice == choice,
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onFgChoice(choice)
                    },
                    label = {
                        Text(
                            when (choice) {
                                "THEME" -> tr("跟隨主題", lang)
                                "BLACK" -> tr("黑", lang)
                                "PURPLE" -> tr("紫", lang)
                                "PINK" -> tr("粉", lang)
                                else -> tr("藍", lang)
                            }
                        )
                    }
                )
            }
        }
        Text(tr("糾錯等級（越高越耐遮擋，碼也越密）", lang), style = if (expressive) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EC_CHOICES) { choice ->
                FilterChip(
                    selected = ecChoice == choice,
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onEcChoice(choice)
                    },
                    label = { Text(choice) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("中心放 App 圖標", lang), style = MaterialTheme.typography.bodyLarge)
                Text(
                    tr("好看，但會蓋住中間一塊，建議糾錯選 Q 或 H", lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = centerIcon,
                // Accessibility (v1.0.219): same unnamed-switch
                // gap as the batch switch above — the row is not
                // clickable, so the switch carries its own name.
                modifier = Modifier.semantics {
                    contentDescription = tr("中心放 App 圖標", lang)
                },
                onCheckedChange = { now ->
                    com.tuxunqr.android.util.Feedback.lightTap(context)
                    onCenterIcon(now)
                }
            )
        }
    }
}

@Composable
private fun ValidationHintLine(
    hint: com.tuxunqr.android.qr.CreateValidation.Hint
) {
    Text(
        hint.message,
        color = if (hint.error) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium
    )
}

/**
 * A form switch row (v1.0.164): title plus one plain-language
 * line on the left, the official Switch on the right — the same
 * arrangement as the "中心放 App 圖標" row in the style section.
 */
@Composable
private fun FormSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            // Accessibility (v1.0.219): this row is not clickable,
            // so the switch carries its own name — the label
            // already arrives translated, one fix covers both
            // call sites (hidden network, all-day event).
            modifier = Modifier.semantics {
                contentDescription = label
            },
            onCheckedChange = { now ->
                com.tuxunqr.android.util.Feedback.lightTap(context)
                onCheckedChange(now)
            }
        )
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
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    val options = listOf("WPA", "WEP", "nopass")
    val labels = mapOf("WPA" to tr("WPA/WPA2（最常用）", lang), "WEP" to tr("WEP（老舊）", lang), "nopass" to tr("無密碼", lang))
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = labels[selected] ?: selected,
            onValueChange = { },
            readOnly = true,
            label = { Text(tr("加密方式", lang)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            shape = MaterialTheme.shapes.medium
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(labels[option] ?: option) },
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarcodeFormatDropdown(selected: String, onSelect: (String) -> Unit) {
    val lang = LocalAppLanguage.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = BarcodeLogic.label(selected),
            onValueChange = { },
            readOnly = true,
            label = { Text(tr("條碼格式", lang)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            shape = MaterialTheme.shapes.medium
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BarcodeLogic.SUPPORTED.forEach { option ->
                DropdownMenuItem(
                    text = { Text(BarcodeLogic.label(option)) },
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** White rounded card holding a generated code bitmap (QR or 1D barcode). */
@Composable
fun CodeBitmapCard(bitmap: Bitmap?, wide: Boolean = false) {
    val lang = LocalAppLanguage.current
    if (bitmap == null) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (wide) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = tr("生成的條碼", lang),
                    modifier = Modifier.fillMaxWidth().height(110.dp)
                )
            } else {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = tr("生成的 QR 碼", lang),
                    modifier = Modifier.size(240.dp)
                )
            }
        }
    }
}

/** Backwards-compatible name used elsewhere. */
@Composable
fun QrBitmapCard(bitmap: Bitmap?) = CodeBitmapCard(bitmap, wide = false)

/** Reopen a created code from history: big image + raw text + save/share. */
@Composable
fun QrViewScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    text: String,
    format: String?,
    onBack: () -> Unit,
    /** The backing history entry's note; null hides the section. */
    note: String? = null,
    onNoteChange: (String) -> Unit = {},
    /** The backing entry's pinned state; null hides the pin row
     *  entirely (same gate as [note]). */
    pinned: Boolean? = null,
    onPinnedChange: (Boolean) -> Unit = {},
    /** Initial 1D height tier (the create draft's saved choice);
     *  adjustable on this page without writing back to the draft. */
    barcodeHeightTier: String =
        com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_HEIGHT_TIER
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Same ephemeral save/share caption as the create page.
    var caption by remember { mutableStateOf("") }
    var barcodeHeight by remember {
        mutableStateOf(
            com.tuxunqr.android.qr.ImageSizeLogic
                .normalizeHeightTier(barcodeHeightTier)
        )
    }
    val isBarcode = format != null && format != "QR_CODE" &&
        format != "NOISE"
    val bitmap = remember(text, format, barcodeHeight) {
        com.tuxunqr.android.util.CodeRender.render(
            text, format ?: "QR_CODE",
            heightTier = barcodeHeight
        )
    }
    /**
     * Classic full-screen code page (v1.0.279 and earlier): the
     * Scaffold block moved out of the QrViewScreen body verbatim,
     * only re-indented one level. Nothing in it changed.
     */
    @Composable
    fun ClassicQrViewLayout() {
        Scaffold(
            topBar = {
                BackTopBar(
                    when {
                        format == "NOISE" -> tr("查看噪點碼", lang)
                        isBarcode -> tr("查看條碼", lang)
                        else -> tr("查看 QR 碼", lang)
                    },
                    onBack
                )
            },
            snackbarHost = { SnackbarHost(snackbar) }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                ZoomableCodeCard(bitmap = bitmap, wide = isBarcode)
                if (com.tuxunqr.android.qr.ImageSizeLogic
                        .isOneDimensional(format)
                ) {
                    Spacer(Modifier.height(16.dp))
                    BarcodeHeightRow(
                        tier = barcodeHeight,
                        onSelect = { barcodeHeight = it }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    // Selectable like the result page (v1.0.171).
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(
                            text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                // Pin toggle (v1.0.81), same row as the result page;
                // only with a backing history entry.
                if (pinned != null) {
                    Spacer(Modifier.height(16.dp))
                    com.tuxunqr.android.ui.components.PinSection(
                        pinned = pinned,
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
                // The entry's own note (v1.0.51), same section as the
                // result page; only with a backing history entry.
                if (note != null) {
                    Spacer(Modifier.height(16.dp))
                    com.tuxunqr.android.ui.components.NoteSection(
                        note = note,
                        onSave = { saved ->
                            onNoteChange(saved)
                            scope.launch {
                                snackbar.showSnackbar(
                                    if (saved.isBlank()) tr("備註已清除", lang) else tr("備註已保存", lang)
                                )
                            }
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(tr("圖片標題（可選）", lang)) },
                    supportingText = { Text(tr("保存或分享時印在碼圖下方，留空就是純碼圖", lang)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            val bmp = bitmap ?: return@FilledTonalButton
                            val fileName = FileNames.codeImageFileName(System.currentTimeMillis())
                            when (val result = Actions.saveBitmapToDownloads(
                                context,
                                com.tuxunqr.android.util.CodeRender.exitBitmap(
                                    bmp,
                                    format ?: "QR_CODE",
                                    com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_SIZE,
                                    barcodeHeight,
                                    caption
                                ),
                                fileName
                            , lang)) {
                                is Actions.SaveImageResult.Ok ->
                                    scope.launch {
                                        snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                    }
                                is Actions.SaveImageResult.Failed ->
                                    scope.launch {
                                        com.tuxunqr.android.util.Feedback.error(context)
                                        snackbar.showSnackbar(result.reason)
                                    }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text(tr("保存到下載", lang)) }
                    FilledTonalButton(
                        onClick = {
                            com.tuxunqr.android.util.Feedback.lightTap(context)
                            val bmp = bitmap ?: return@FilledTonalButton
                            if (!Actions.shareBitmap(
                                    context,
                                    com.tuxunqr.android.util.CodeRender.exitBitmap(
                                        bmp,
                                        format ?: "QR_CODE",
                                        com.tuxunqr.android.qr.ImageSizeLogic
                                            .DEFAULT_SIZE,
                                        barcodeHeight,
                                        caption
                                    )
                                , lang)
                            ) {
                                scope.launch {
                                    snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text(tr("分享", lang)) }
                }
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = {
                        com.tuxunqr.android.util.Feedback.lightTap(context)
                        val bmp = bitmap ?: return@FilledTonalButton
                        val toPrint = com.tuxunqr.android.util.CodeRender
                            .exitBitmap(
                                bmp,
                                format ?: "QR_CODE",
                                com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_SIZE,
                                barcodeHeight
                            )
                        if (!com.tuxunqr.android.util.CodePrint.print(context, toPrint, lang)) {
                            scope.launch {
                                snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text(tr("打印", lang)) }
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = {
                        // Copy-all (v1.0.94): the same human-readable
                        // text the result page copies and shares — the
                        // payload is classified back and run through
                        // ShareTextLogic, the one assembly. Plain text
                        // passes through verbatim; any failure falls
                        // back to copying the raw text.
                        val classified = try {
                            com.tuxunqr.android.qr.classifyContent(text, format)
                        } catch (e: Exception) {
                            null
                        }
                        val toCopy = try {
                            com.tuxunqr.android.qr.ShareTextLogic.textFor(
                                classified
                                    ?: com.tuxunqr.android.qr.classifyContent(
                                        text, format
                                    ),
                                format,
                                note ?: ""
                            )
                        } catch (e: Exception) {
                            text
                        }
                        Actions.copyText(
                            context, toCopy,
                            classified?.let {
                                com.tuxunqr.android.qr.ClipboardLogic
                                    .isSensitive(it)
                            } ?: false
                        )
                        scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text(tr("複製全部", lang)) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    /**
     * New full-screen code page (v1.0.280, Material 3 Expressive
     * 1.5.0): the same order and content the user fixed — the big
     * code image, the barcode height row for 1D codes, the raw
     * text card, the pin and note sections when backed by a
     * history entry, the caption field, and the save / share /
     * print / copy-all buttons — redrawn under
     * MaterialExpressiveTheme with the expressive motion scheme,
     * an extra-large raw-text card, and buttons on
     * ButtonDefaults.shapes(), with a staggered entrance across
     * nine blocks. The colour scheme is the app's own current
     * four-theme palette, passed straight through. The code
     * rendering, the save / share / print / copy-all behaviour,
     * the pin and note callbacks, and all haptics follow the old
     * page exactly. The spacers sit outside the Enter blocks, in
     * the outer Column, so the 16dp group gaps, the 12dp gap
     * between print and copy-all, and the 24dp tail are exactly
     * the old page's.
     */
    @Composable
    fun ExpressiveQrViewLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            Scaffold(
                topBar = {
                    BackTopBar(
                        when {
                            format == "NOISE" -> tr("查看噪點碼", lang)
                            isBarcode -> tr("查看條碼", lang)
                            else -> tr("查看 QR 碼", lang)
                        },
                        onBack,
                        expressive = true
                    )
                },
                snackbarHost = { SnackbarHost(snackbar) }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    ExpressiveQrViewEnter(0) {
                        ZoomableCodeCard(bitmap = bitmap, wide = isBarcode)
                    }
                    if (com.tuxunqr.android.qr.ImageSizeLogic
                            .isOneDimensional(format)
                    ) {
                        Spacer(Modifier.height(16.dp))
                        ExpressiveQrViewEnter(1) {
                            BarcodeHeightRow(
                                tier = barcodeHeight,
                                onSelect = { barcodeHeight = it },
                                expressive = true
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveQrViewEnter(2) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            // Selectable like the result page (v1.0.171).
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                Text(
                                    text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    // Pin toggle (v1.0.81), same row as the result page;
                    // only with a backing history entry.
                    if (pinned != null) {
                        Spacer(Modifier.height(16.dp))
                        ExpressiveQrViewEnter(3) {
                            com.tuxunqr.android.ui.components.PinSection(
                                pinned = pinned,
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
                    }
                    // The entry's own note (v1.0.51), same section as the
                    // result page; only with a backing history entry.
                    if (note != null) {
                        Spacer(Modifier.height(16.dp))
                        ExpressiveQrViewEnter(4) {
                            com.tuxunqr.android.ui.components.NoteSection(
                                note = note,
                                expressive = true,
                                onSave = { saved ->
                                    onNoteChange(saved)
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            if (saved.isBlank()) tr("備註已清除", lang) else tr("備註已保存", lang)
                                        )
                                    }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveQrViewEnter(5) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            label = { Text(tr("圖片標題（可選）", lang)) },
                            supportingText = { Text(tr("保存或分享時印在碼圖下方，留空就是純碼圖", lang)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    ExpressiveQrViewEnter(6) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = bitmap ?: return@FilledTonalButton
                                    val fileName = FileNames.codeImageFileName(System.currentTimeMillis())
                                    when (val result = Actions.saveBitmapToDownloads(
                                        context,
                                        com.tuxunqr.android.util.CodeRender.exitBitmap(
                                            bmp,
                                            format ?: "QR_CODE",
                                            com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_SIZE,
                                            barcodeHeight,
                                            caption
                                        ),
                                        fileName
                                    , lang)) {
                                        is Actions.SaveImageResult.Ok ->
                                            scope.launch {
                                                snackbar.showSnackbar(tr("已保存到下載目錄：%s", lang).format(result.fileName))
                                            }
                                        is Actions.SaveImageResult.Failed ->
                                            scope.launch {
                                                com.tuxunqr.android.util.Feedback.error(context)
                                                snackbar.showSnackbar(result.reason)
                                            }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shapes = ButtonDefaults.shapes()
                            ) { Text(tr("保存到下載", lang)) }
                            FilledTonalButton(
                                onClick = {
                                    com.tuxunqr.android.util.Feedback.lightTap(context)
                                    val bmp = bitmap ?: return@FilledTonalButton
                                    if (!Actions.shareBitmap(
                                            context,
                                            com.tuxunqr.android.util.CodeRender.exitBitmap(
                                                bmp,
                                                format ?: "QR_CODE",
                                                com.tuxunqr.android.qr.ImageSizeLogic
                                                    .DEFAULT_SIZE,
                                                barcodeHeight,
                                                caption
                                            )
                                        , lang)
                                    ) {
                                        scope.launch {
                                            snackbar.showSnackbar(tr("分享沒能打開，請再試一次", lang))
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                shapes = ButtonDefaults.shapes()
                            ) { Text(tr("分享", lang)) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ExpressiveQrViewEnter(7) {
                        FilledTonalButton(
                            onClick = {
                                com.tuxunqr.android.util.Feedback.lightTap(context)
                                val bmp = bitmap ?: return@FilledTonalButton
                                val toPrint = com.tuxunqr.android.util.CodeRender
                                    .exitBitmap(
                                        bmp,
                                        format ?: "QR_CODE",
                                        com.tuxunqr.android.qr.ImageSizeLogic.DEFAULT_SIZE,
                                        barcodeHeight
                                    )
                                if (!com.tuxunqr.android.util.CodePrint.print(context, toPrint, lang)) {
                                    scope.launch {
                                        snackbar.showSnackbar(tr("打印沒能打開，請再試一次", lang))
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shapes = ButtonDefaults.shapes()
                        ) { Text(tr("打印", lang)) }
                    }
                    Spacer(Modifier.height(12.dp))
                    ExpressiveQrViewEnter(8) {
                        FilledTonalButton(
                            onClick = {
                                // Copy-all (v1.0.94): the same human-readable
                                // text the result page copies and shares — the
                                // payload is classified back and run through
                                // ShareTextLogic, the one assembly. Plain text
                                // passes through verbatim; any failure falls
                                // back to copying the raw text.
                                val classified = try {
                                    com.tuxunqr.android.qr.classifyContent(text, format)
                                } catch (e: Exception) {
                                    null
                                }
                                val toCopy = try {
                                    com.tuxunqr.android.qr.ShareTextLogic.textFor(
                                        classified
                                            ?: com.tuxunqr.android.qr.classifyContent(
                                                text, format
                                            ),
                                        format,
                                        note ?: ""
                                    )
                                } catch (e: Exception) {
                                    text
                                }
                                Actions.copyText(
                                    context, toCopy,
                                    classified?.let {
                                        com.tuxunqr.android.qr.ClipboardLogic
                                            .isSensitive(it)
                                    } ?: false
                                )
                                scope.launch { snackbar.showSnackbar(tr("已複製", lang)) }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shapes = ButtonDefaults.shapes()
                        ) { Text(tr("複製全部", lang)) }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveQrViewLayout()
    } else {
        ClassicQrViewLayout()
    }
}

/**
 * Staggered entrance for one code-view block (v1.0.280):
 * same look as the other M3E pages — fade in plus a short rise,
 * 300ms, 60ms more delay per block, runs once when the code page
 * opens — but collapse-proof. The v1.0.274 theme page drove
 * its entrance through AnimatedVisibility + MutableTransitionState
 * and folded to zero height after a state change on the user's
 * phone (.275 fix); this helper lays the content out at full
 * size always and only animates drawing, so it can never fold.
 * Every block on this page is single-child (block 6's Row is its
 * only child), so no block needs a Column wrap; the conditional
 * blocks 1/3/4 keep their if outside the Enter, with the Spacer
 * and the Enter together inside the if.
 */
@Composable
private fun ExpressiveQrViewEnter(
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
