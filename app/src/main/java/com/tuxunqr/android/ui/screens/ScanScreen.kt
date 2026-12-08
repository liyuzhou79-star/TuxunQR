@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.tuxunqr.android.ui.screens

import com.tuxunqr.android.ui.LocalAppLanguage
import com.tuxunqr.android.data.UiStyle
import com.tuxunqr.android.data.tr
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuxunqr.android.qr.DecodedCode
import com.tuxunqr.android.qr.MinIntervalGate
import com.tuxunqr.android.qr.QrAndroid
import com.tuxunqr.android.qr.ScanContent
import com.tuxunqr.android.qr.classifyContent
import com.tuxunqr.android.qr.shouldAutoOpenUrl
import com.tuxunqr.android.util.Actions
import com.tuxunqr.android.util.Feedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/** One item collected during a continuous-scan batch. [timestamp]
 *  is when it was scanned (or imported); the batch export prints it. */
data class BatchItem(
    val id: Long,
    val text: String,
    val format: String,
    val timestamp: Long = System.currentTimeMillis()
)

private sealed interface CameraBindState {
    data object Binding : CameraBindState
    data object Ready : CameraBindState
    data class Failed(val reason: String) : CameraBindState
}

/** Shared handles on the bound camera, filled in by [CameraPreview]. */
private class CameraRig {
    var camera by mutableStateOf<Camera?>(null)
    var previewView: PreviewView? = null
    var maxZoom by mutableStateOf(1f)
    var zoom by mutableStateOf(1f)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ScanScreen(
    uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    vibrateOnScan: Boolean,
    soundOnScan: Boolean,
    invertScan: Boolean,
    autoCopyOnScan: Boolean,
    autoOpenUrlOnScan: Boolean,
    continuousAutoSave: Boolean,
    continuousDedupeOnce: Boolean = false,
    viewfinderSizeDp: Int = 264,
    autoTorchOnLowLight: Boolean = false,
    keepScreenOnScan: Boolean = true,
    powerSaveScan: Boolean = false,
    onBack: () -> Unit,
    onSingleResult: (DecodedCode) -> Unit,
    onOpenResult: (DecodedCode) -> Unit,
    onRecord: (DecodedCode) -> Unit,
    onBatchFinish: (List<DecodedCode>) -> Unit,
    onOpenHistory: () -> Unit,
    latestEntry: com.tuxunqr.android.data.HistoryEntry? = null,
    onOpenLatest: (com.tuxunqr.android.data.HistoryEntry) -> Unit = {},
    /** Toggle state the page opens with (v1.0.64, see
     *  ScanMemoryLogic); its torchOn is always false by design. */
    initialMemory: com.tuxunqr.android.qr.ScanMemoryLogic.EntryState =
        com.tuxunqr.android.qr.ScanMemoryLogic.EntryState(
            continuous = false, frontCamera = false, torchOn = false
        ),
    /** Called whenever a remembered toggle changes. */
    onScanMemoryChange: (continuous: Boolean, frontCamera: Boolean) -> Unit =
        { _, _ -> }
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    // Keep the screen awake while scanning (opt-out in settings):
    // a plain window flag, no permission involved. Set on entry,
    // cleared the moment the scan page leaves composition.
    DisposableEffect(keepScreenOnScan) {
        val window = context.findActivity()?.window
        if (keepScreenOnScan) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var requestedOnce by rememberSaveable { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var successCode by remember { mutableStateOf<DecodedCode?>(null) }
    var bindState by remember { mutableStateOf<CameraBindState>(CameraBindState.Binding) }
    var bindKey by remember { mutableStateOf(0) }
    var useFrontCamera by remember { mutableStateOf(initialMemory.frontCamera) }
    val rig = remember { CameraRig() }

    // Low-light hint: fed by throttled luminance samples from the
    // analyzer; the tracker needs a few dark samples in a row.
    val lowLightTracker = remember { com.tuxunqr.android.qr.LowLightTracker() }
    var lowLight by remember { mutableStateOf(false) }
    // Automatic torch (opt-in): the state machine decides, manual
    // toggles always win — see AutoTorchLogic.
    val autoTorch = remember { com.tuxunqr.android.qr.AutoTorchLogic() }

    fun manualTorch(next: Boolean) {
        torchOn = next
        autoTorch.onManualToggle(next)
    }

    // Volume keys toggle the torch while this page is showing
    // (v1.0.66): MainActivity's onKeyDown consults the bus and
    // calls back through manualTorch, so a key press is a manual
    // toggle in every respect — automatic-torch bookkeeping too.
    // Leaving the page unregisters everything.
    DisposableEffect(Unit) {
        com.tuxunqr.android.ui.ScanTorchKeyBus.onScanPage = true
        com.tuxunqr.android.ui.ScanTorchKeyBus.toggleTorch =
            {
                Feedback.lightTap(context)
                manualTorch(!torchOn)
            }
        onDispose {
            com.tuxunqr.android.ui.ScanTorchKeyBus.onScanPage = false
            com.tuxunqr.android.ui.ScanTorchKeyBus.hasFlashUnit = false
            com.tuxunqr.android.ui.ScanTorchKeyBus.toggleTorch = null
        }
    }
    // The flash flag follows the bound camera: unbound (no
    // permission yet) or a flash-less camera means the volume
    // keys keep their normal job.
    LaunchedEffect(rig.camera) {
        com.tuxunqr.android.ui.ScanTorchKeyBus.hasFlashUnit =
            rig.camera?.cameraInfo?.hasFlashUnit() == true
    }

    var continuous by rememberSaveable { mutableStateOf(initialMemory.continuous) }
    var batch by remember { mutableStateOf<List<BatchItem>>(emptyList()) }
    var batchExpanded by remember { mutableStateOf(false) }
    var flashItem by remember { mutableStateOf<DecodedCode?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    // Freeze-frame confirmation (v1.0.102, single mode only):
    // a confirmed hit freezes its own frame with a marker on the
    // code; nothing is recorded until the user taps the confirm
    // button. freezePending covers the off-thread build so a
    // second hit cannot start a second freeze.
    var frozen by remember { mutableStateOf<FrozenScan?>(null) }
    var freezePending by remember { mutableStateOf(false) }

    // Gallery multi-code picker (v1.0.143): a single imported
    // picture that holds two or more codes shows them as markers
    // on the picture itself; tapping one follows the ordinary
    // single-import flow for that code. Only ever set from the
    // gallery launcher's single-picture, non-continuous branch.
    var galleryPick by remember { mutableStateOf<MultiCodePick?>(null) }

    // No-hit rotating hints (v1.0.127): a pure display layer.
    // lastHitAtMs is the wait clock — page entry and every
    // confirmed hit reset it; the ticker only republishes the
    // current time. ScanHintLogic decides what (if anything)
    // shows; nothing here feeds back into decoding, the
    // cross-frame confirmation or the freeze state machine.
    var lastHitAtMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var hintNowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasPermission) {
        while (true) {
            hintNowMs = System.currentTimeMillis()
            delay(500)
        }
    }

    fun beginFreeze(capture: QrAndroid.FrameCapture) {
        val confirmed = capture.code ?: return
        lastHitAtMs = System.currentTimeMillis()
        if (freezePending || frozen != null || successCode != null) return
        freezePending = true
        scope.launch {
            val built = withContext(Dispatchers.Default) {
                buildFrozenFrame(capture, confirmed, useFrontCamera)
            }
            freezePending = false
            if (built != null) {
                frozen = built
                // The success feedback belongs to the moment the
                // code is recognised — the freeze appearing —
                // not to the later confirm tap.
                Feedback.scanSuccess(context, vibrateOnScan, soundOnScan)
            }
        }
    }

    fun cancelFreeze() {
        if (frozen == null) return
        frozen = null
        // Back to scanning: the no-hit wait starts over, so the
        // rotating hints do not reappear the instant the freeze
        // is dismissed (v1.0.127).
        lastHitAtMs = System.currentTimeMillis()
        Feedback.lightTap(context)
    }

    fun confirmFrozen() {
        val state = frozen ?: return
        val decoded = state.codes[state.selectedIndex]
        frozen = null
        lastHitAtMs = System.currentTimeMillis()
        Feedback.lightTap(context)
        // The single-mode tail of handleDecoded, run only now
        // that the user confirmed: habit switches fire here,
        // never at decode time.
        // Encrypted envelopes are not auto-copied (v1.0.107):
        // copying ciphertext helps nobody; the plaintext can be
        // copied from the result page after unlocking. Classify
        // first so the copy can carry the sensitivity flag
        // (v1.0.191: a WiFi password in the raw text, or a
        // login token, must not show in the system preview).
        val content = classifyContent(decoded.text, decoded.format)
        if (autoCopyOnScan &&
            !com.tuxunqr.android.qr.SecretEnvelope.isEnvelope(decoded.text)
        ) {
            Actions.copyText(
                context, decoded.text,
                com.tuxunqr.android.qr.ClipboardLogic.isSensitive(content)
            )
        }
        if (autoOpenUrlOnScan && content is ScanContent.Url &&
            shouldAutoOpenUrl(decoded.text, content) &&
            Actions.openUrl(context, content.url)
        ) {
            onRecord(decoded)
            successCode = decoded
            scope.launch {
                snackbar.showSnackbar(tr("已自動打開網址，並存進歷史", lang))
                delay(600)
                successCode = null
            }
            return
        }
        successCode = decoded
        scope.launch {
            delay(450)
            onSingleResult(decoded)
        }
    }

    BackHandler(enabled = frozen != null) {
        cancelFreeze()
    }
    BackHandler(enabled = galleryPick != null) {
        galleryPick = null
    }
    // One gate decides what joins the batch (v1.0.75): the
    // 3-second anti-jitter window, or — with the dedupe-once
    // habit on — once per batch. The skip count is mirrored
    // into Compose state for the batch bar's hint line.
    val dedupGate = remember(continuousDedupeOnce) {
        com.tuxunqr.android.qr.ScanDedupGate(continuousDedupeOnce)
    }
    var dedupSkipped by remember { mutableStateOf(0) }
    val feedbackGate = remember { MinIntervalGate(300) }

    var focusMarker by remember { mutableStateOf<Pair<Offset, Long>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        requestedOnce = true
    }

    // Returning from the system settings page must refresh the state.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun handleDecoded(decoded: DecodedCode, immediate: Boolean = false) {
        val now = System.currentTimeMillis()
        // Any decoded hit — even one the dedupe gate then skips —
        // means a code is in front of the camera: the no-hit wait
        // starts over (v1.0.127).
        lastHitAtMs = now
        if (continuous) {
            if (!dedupGate.shouldRecord(decoded.text, decoded.format, now)) {
                dedupSkipped = dedupGate.skippedOnceCount
                return
            }
            batch = batch + BatchItem(System.nanoTime(), decoded.text, decoded.format, now)
            if (continuousAutoSave) onRecord(decoded)
            if (feedbackGate.tryPass(now)) {
                Feedback.scanSuccess(context, vibrateOnScan, soundOnScan)
            }
            flashItem = decoded
            scope.launch {
                delay(500)
                if (flashItem == decoded) flashItem = null
            }
            return
        }
        if (successCode != null) return
        // Encrypted envelopes are not auto-copied (v1.0.107):
        // copying ciphertext helps nobody; the plaintext can be
        // copied from the result page after unlocking. Classify
        // first so the copy can carry the sensitivity flag
        // (v1.0.191).
        val content = classifyContent(decoded.text, decoded.format)
        if (autoCopyOnScan &&
            !com.tuxunqr.android.qr.SecretEnvelope.isEnvelope(decoded.text)
        ) {
            Actions.copyText(
                context, decoded.text,
                com.tuxunqr.android.qr.ClipboardLogic.isSensitive(content)
            )
        }
        if (autoOpenUrlOnScan && content is ScanContent.Url &&
            shouldAutoOpenUrl(decoded.text, content) &&
            Actions.openUrl(context, content.url)
        ) {
            // Habit: open the URL right away and stay on the scan page.
            onRecord(decoded)
            Feedback.scanSuccess(context, vibrateOnScan, soundOnScan)
            successCode = decoded
            scope.launch {
                snackbar.showSnackbar(tr("已自動打開網址，並存進歷史", lang))
                delay(600)
                successCode = null
            }
            return
        }
        successCode = decoded
        Feedback.scanSuccess(context, vibrateOnScan, soundOnScan)
        if (immediate) {
            // Gallery single import (v1.0.121): the picture path
            // is one-shot — no cross-frame or freeze confirmation
            // ever applied — and the result page follows with no
            // artificial pause, so a short-lived code is seen and
            // acted on as fast as possible. The success feedback
            // above still fires; only the 450ms beat is skipped.
            onSingleResult(decoded)
        } else {
            scope.launch {
                delay(450)
                onSingleResult(decoded)
            }
        }
    }

    // Gallery import is multi-select: one picture keeps the old
    // single-picture flow; several pictures (or continuous mode)
    // decode one by one and land in a summary the user can browse.
    var gallerySummary by remember {
        mutableStateOf<com.tuxunqr.android.qr.GalleryImportLogic.Summary?>(null)
    }
    // How many of the last import's kept items the dedupe-once
    // gate dropped because this batch already had them (v1.0.77
    // audit fix): the summary dialog counts recognised codes,
    // so without this line its numbers and the batch's would
    // quietly disagree while dedupe-once is on.
    var galleryGateSkipped by remember { mutableStateOf(0) }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(
            com.tuxunqr.android.qr.GalleryImportLogic.MAX_IMAGES
        )
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            var singleDims: Pair<Int, Int>? = null
            var singleMulti: QrAndroid.MultiDecode? = null
            val results = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    try {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                            // Source-size cap (v1.0.149): a
                            // full-sensor photo is a 96-200 MB
                            // bitmap nobody downstream needs.
                            val (tw, th) =
                                com.tuxunqr.android.qr.GalleryImportLogic
                                    .sourceDecodeSize(
                                        info.size.width, info.size.height
                                    )
                            decoder.setTargetSize(tw, th)
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = false
                        }
                        if (uris.size == 1) {
                            singleDims = bitmap.width to bitmap.height
                            if (!continuous) {
                                // Multi-code pass for the picker
                                // (v1.0.143): only the single,
                                // non-continuous flow can show it.
                                singleMulti = QrAndroid.decodeBitmapMulti(bitmap)
                            }
                        }
                        QrAndroid.decodeBitmap(bitmap)
                    } catch (e: Exception) {
                        null
                    }
                }
            }
            if (uris.size == 1 && !continuous) {
                val multi = singleMulti
                val decoded = results.single()
                if (multi != null &&
                    com.tuxunqr.android.qr.MultiPickLogic.route(
                        multi.codes.size, decoded != null
                    ) == com.tuxunqr.android.qr.MultiPickLogic.Route.PICK
                ) {
                    // Two or more codes in one picture: the user
                    // picks on the picture itself. Nothing is
                    // recorded until a marker is tapped.
                    galleryPick = MultiCodePick(multi.bitmap, multi.codes)
                    return@launch
                }
                if (decoded != null) {
                    handleDecoded(decoded, immediate = true)
                } else {
                    Feedback.error(context)
                    // A picture shaped like the pre-v1.0.129
                    // squeezed save gets one extra honest line:
                    // that copy was deformed when it was saved.
                    val dims = singleDims
                    val squashLine = if (dims != null &&
                        com.tuxunqr.android.qr.GalleryImportLogic
                            .looksLikeSquashedSave(dims.first, dims.second)
                    ) {
                        tr("；如果這張是舊版存的噪點碼圖（存的時候被壓變形了），可以改用相機對著這張圖掃，或者用新版重新生成一張", lang)
                    } else {
                        ""
                    }
                    snackbar.showSnackbar(tr("這張圖裡沒找到 QR 碼或條碼（鏡像已自動翻正試過）；有時效的碼請截圖後立刻導入%s", lang).format(squashLine))
                }
                return@launch
            }
            val summary = com.tuxunqr.android.qr.GalleryImportLogic.summarize(results)
            val gateSkippedBefore = dedupGate.skippedOnceCount
            // Kept items follow the same history rules as camera
            // scans: continuous mode collects them into the batch
            // (auto-save records them right away), otherwise each
            // one is recorded directly.
            summary.kept.forEachIndexed { index, decoded ->
                if (continuous) {
                    // Imports join the batch through the same
                    // dedup gate as camera hits (v1.0.75): with
                    // dedupe-once on, a code already in this batch
                    // is skipped here too; with it off the gate
                    // keeps the historical always-land behaviour.
                    if (dedupGate.shouldRecordImport(
                            decoded.text, decoded.format,
                            System.currentTimeMillis()
                        )
                    ) {
                        batch = batch + BatchItem(
                            System.nanoTime() + index, decoded.text,
                            decoded.format, System.currentTimeMillis()
                        )
                        if (continuousAutoSave) onRecord(decoded)
                    }
                    dedupSkipped = dedupGate.skippedOnceCount
                } else {
                    onRecord(decoded)
                }
            }
            galleryGateSkipped = if (continuous) {
                dedupGate.skippedOnceCount - gateSkippedBefore
            } else {
                0
            }
            if (summary.kept.isEmpty()) {
                Feedback.error(context)
                snackbar.showSnackbar(tr("這批圖裡沒找到 QR 碼或條碼", lang))
            } else {
                if (continuous) batchExpanded = true
                gallerySummary = summary
            }
        }
    }
    val openGallery = {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Batch export: same shape as the history export (one shared
    // formatting implementation in HistoryExport), written to the
    // document the user picks. No new permission.
    var pendingBatchExt by remember { mutableStateOf<String?>(null) }
    val batchExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        val ext = pendingBatchExt
        pendingBatchExt = null
        if (uri == null || ext == null) return@rememberLauncherForActivityResult
        val rows = batch.map {
            com.tuxunqr.android.data.HistoryExport.ExportRow(
                kind = com.tuxunqr.android.data.HistoryEntry.KIND_SCAN,
                format = it.format,
                content = it.text,
                timestamp = it.timestamp
            )
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val text = if (ext == "csv") {
                        com.tuxunqr.android.data.HistoryExport.formatCsvRows(rows, lang)
                    } else {
                        com.tuxunqr.android.data.HistoryExport.formatTxtRows(
                            rows, tr("TuxunQR 連續掃描本批（共 %s 條）", lang).format(rows.size)
                        , lang)
                    }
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
            snackbar.showSnackbar(
                if (ok) tr("已導出本批 %s 條", lang).format(rows.size) else tr("導出失敗，請再試一次", lang)
            )
        }
    }
    val exportBatch = { ext: String ->
        pendingBatchExt = ext
        batchExportLauncher.launch(
            com.tuxunqr.android.data.HistoryExport.batchFileName(
                System.currentTimeMillis(), ext
            )
        )
    }

    fun finishBatch() {
        if (!continuousAutoSave && batch.isNotEmpty()) {
            onBatchFinish(batch.map { DecodedCode(it.text, it.format) })
        }
        batch = emptyList()
        dedupGate.reset()
        dedupSkipped = 0
        onBack()
    }

    // Leaving with unsaved batch items asks first (auto-save batches
    // are already in history, so they can just leave).
    BackHandler(enabled = continuous && batch.isNotEmpty() && !continuousAutoSave) {
        confirmExit = true
    }

    fun setZoom(value: Float) {
        val cam = rig.camera ?: return
        val clamped = value.coerceIn(1f, rig.maxZoom.coerceAtLeast(1f))
        try {
            cam.cameraControl.setZoomRatio(clamped)
            rig.zoom = clamped
        } catch (e: Exception) {
            // zoom is best-effort; never let it break scanning
        }
    }

    fun focusAt(offset: Offset) {
        val view = rig.previewView ?: return
        val cam = rig.camera ?: return
        try {
            val point = view.meteringPointFactory.createPoint(offset.x, offset.y)
            val action = FocusMeteringAction.Builder(point).build()
            cam.cameraControl.startFocusAndMetering(action)
            focusMarker = offset to System.currentTimeMillis()
            Feedback.lightTap(context)
        } catch (e: Exception) {
            // focusing is best-effort
        }
    }
    LaunchedEffect(focusMarker) {
        if (focusMarker != null) {
            delay(1000)
            focusMarker = null
        }
    }

    // The one accent the scan page draws straight onto the camera
    // image (slider, switch): the theme primary passed through the
    // same 3:1-against-black gate as the viewfinder frame, so a
    // near-black primary (mono light) falls back to white instead
    // of vanishing into the dark preview (v1.0.44 audit).
    val scanAccent = Color(
        com.tuxunqr.android.qr.ScanOverlayLogic.frameColorArgb(
            MaterialTheme.colorScheme.primary.toArgb().toLong() and 0xFFFFFFFFL
        ).toInt()
    )

    // Two layouts, one page state (v1.0.267): the classic
    // layout is the pre-M3E page moved here word for word;
    // the expressive layout is the same page redrawn in the
    // latest M3E. Both are local so they capture the page's
    // state directly — threading ~50 values through top-level
    // parameters would have rewritten the classic body.
    @Composable
    fun ClassicScanLayout() {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().background(Color.Black)
        ) {
            // Landscape: controls move to a side column so they never
            // cover the viewfinder; portrait keeps the bottom layout.
            val landscape = com.tuxunqr.android.qr.LayoutLogic
                .isLandscape(maxWidth.value.toInt(), maxHeight.value.toInt())
            val effectiveFrameDp = com.tuxunqr.android.qr.LayoutLogic
                .scanFrameDp(viewfinderSizeDp, maxHeight.value.toInt(), landscape)
            if (hasPermission) {
                CameraPreview(
                    rig = rig,
                    lifecycleOwner = lifecycleOwner,
                    selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                    else CameraSelector.DEFAULT_BACK_CAMERA,
                    bindKey = bindKey,
                    torchOn = torchOn,
                    enabled = continuous ||
                        (successCode == null && frozen == null && !freezePending),
                    invertScan = invertScan,
                    powerSaveScan = powerSaveScan,
                    onBindState = { bindState = it },
                    onLuminance = { avg ->
                        lowLight = lowLightTracker.record(avg)
                        if (autoTorchOnLowLight &&
                            rig.camera?.cameraInfo?.hasFlashUnit() == true
                        ) {
                            when (autoTorch.onSample(lowLight)) {
                                com.tuxunqr.android.qr.AutoTorchLogic.Action.TURN_ON ->
                                    torchOn = true
                                com.tuxunqr.android.qr.AutoTorchLogic.Action.TURN_OFF ->
                                    torchOn = false
                                com.tuxunqr.android.qr.AutoTorchLogic.Action.NONE -> Unit
                            }
                        }
                    },
                    onFrameDecoded = { capture ->
                        val code = capture.code
                        if (code != null) {
                            if (continuous) {
                                // Continuous mode keeps the direct
                                // flow: the batch bar is its
                                // confirmation point (design card).
                                handleDecoded(code)
                            } else {
                                beginFreeze(capture)
                            }
                        }
                    }
                )
                // Gesture layer: pinch to zoom, tap to focus.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(rig.camera) {
                            detectTransformGestures { _, _, zoomChange, _ ->
                                if (zoomChange != 1f) setZoom(rig.zoom * zoomChange)
                            }
                        }
                        .pointerInput(rig.camera) {
                            detectTapGestures { offset -> focusAt(offset) }
                        }
                )
                ScanOverlay(
                    success = successCode != null || flashItem != null,
                    frameSizeDp = effectiveFrameDp,
                    landscape = landscape
                )
                focusMarker?.let { (offset, key) ->
                    // The v1.0.1 spec: the ring springs in and fades
                    // out over its one second. The old wiring animated
                    // a float whose target was a constant 1f — initial
                    // value equals target, so the spring never ran and
                    // the ring popped in and out statically (the
                    // v1.0.44 audit moved the scale to this outer box
                    // believing the animation was live; it was not —
                    // corrected in the v1.0.186 motion audit). Two
                    // Animatables keyed on the tap restart per tap.
                    val ringScale = remember(key) {
                        androidx.compose.animation.core.Animatable(1.3f)
                    }
                    val ringAlpha = remember(key) {
                        androidx.compose.animation.core.Animatable(1f)
                    }
                    LaunchedEffect(key) {
                        ringScale.animateTo(
                            1f,
                            androidx.compose.animation.core.spring(
                                dampingRatio = androidx.compose.animation.core
                                    .Spring.DampingRatioMediumBouncy,
                                stiffness = androidx.compose.animation.core
                                    .Spring.StiffnessMedium
                            )
                        )
                    }
                    LaunchedEffect(key) {
                        delay(700)
                        ringAlpha.animateTo(
                            0f,
                            androidx.compose.animation.core.tween(300)
                        )
                    }
                    // White ring plus a thin dark outline, so the ring
                    // reads against bright scenes too (v1.0.44 audit).
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (offset.x - 38.dp.toPx()).roundToInt(),
                                    (offset.y - 38.dp.toPx()).roundToInt()
                                )
                            }
                            .size(76.dp)
                            .scale(ringScale.value)
                            .alpha(ringAlpha.value)
                            .border(1.dp, Color.Black.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
                // Contrast scrims (v1.0.44 audit): the white labels sit
                // directly on the camera image, and the overlay's 45%
                // dim alone leaves them at ~3.4:1 over a white scene —
                // fine for big titles, short of AA for body text. One
                // more gradient layer at the top and at the controls
                // edge brings the worst case to ~9.4:1. Plain background
                // boxes: they never intercept gestures.
                Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.5f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                if (landscape) {
                    Box(
                        modifier = Modifier.align(Alignment.CenterEnd)
                            .fillMaxHeight().width(380.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.5f)
                                    )
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth().height(300.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.5f)
                                    )
                                )
                            )
                    )
                }
                // Rotating no-hit hints (v1.0.127): one plain sentence
                // in a pill under the viewfinder once the wait runs
                // long. Pure display — gated off while a freeze or
                // the success beat owns the screen and while the
                // camera-failed card is up. Darkness is not one of
                // the rotating hints: the dedicated low-light card
                // (with its own torch button) already says so the
                // moment the scene goes dark — a DARK branch here
                // used to exist, but its condition could never hold
                // (v1.0.215) and was removed.
                val currentHint = if (frozen == null && !freezePending &&
                    successCode == null &&
                    bindState !is CameraBindState.Failed
                ) {
                    com.tuxunqr.android.qr.ScanHintLogic.hintAt(
                        hintNowMs - lastHitAtMs
                    )
                } else {
                    null
                }
                Box(
                    modifier = Modifier.align(Alignment.Center)
                        .offset(
                            // The pill belongs to the frame: in
                            // landscape the frame centres beside the
                            // side rail, not on the window (v1.0.185).
                            x = com.tuxunqr.android.qr.LayoutLogic
                                .frameCenterOffsetDp(
                                    maxWidth.value.toInt(),
                                    effectiveFrameDp,
                                    landscape
                                ).dp,
                            y = (effectiveFrameDp / 2 + 30).dp
                        )
                ) {
                    AnimatedContent(
                        targetState = currentHint,
                        transitionSpec = {
                            fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                        },
                        label = "scanHint"
                    ) { hint ->
                        if (hint != null) {
                            Text(
                                tr(com.tuxunqr.android.qr.ScanHintLogic.text(hint), lang),
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .background(
                                        Color.Black.copy(alpha = 0.55f),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                if (bindState is CameraBindState.Failed) {
                    CameraFailedCard(
                        reason = (bindState as CameraBindState.Failed).reason,
                        onRetry = {
                            bindState = CameraBindState.Binding
                            bindKey++
                        },
                        onGallery = openGallery
                    )
                }
            } else {
                NoPermissionContent(
                    requestedOnce = requestedOnce,
                    onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onOpenSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    },
                    onGallery = openGallery
                )
            }

            // Top bar + continuous toggle over the preview. The fixed
            // 40dp top padding became the real status-bar inset plus
            // a small gap (v1.0.102): 40dp overshot on short status
            // bars and undershot on tall ones.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 4.dp, start = 8.dp, end = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        Feedback.lightTap(context)
                        if (continuous && batch.isNotEmpty() && !continuousAutoSave) {
                            confirmExit = true
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("返回", lang),
                            tint = Color.White
                        )
                    }
                    Text(
                        tr("識別QR", lang),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(Modifier.weight(1f))
                    Text(tr("連續掃描", lang), color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(6.dp))
                    Switch(
                        checked = continuous,
                        modifier = Modifier.semantics {
                            contentDescription = tr("連續掃描", lang)
                        },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = scanAccent
                        ),
                        onCheckedChange = { on ->
                            Feedback.lightTap(context)
                            continuous = on
                            onScanMemoryChange(on, useFrontCamera)
                            if (!on) {
                                batch = emptyList()
                                dedupGate.reset()
                                dedupSkipped = 0
                                batchExpanded = false
                            }
                        }
                    )
                }
            }

            // Bottom area (portrait) / side column (landscape):
            // batch bar, zoom slider, controls
            Column(
                modifier = if (landscape) {
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(com.tuxunqr.android.qr.LayoutLogic.SCAN_SIDE_RAIL_DP.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SnackbarHost(snackbar)
                Spacer(Modifier.height(8.dp))
                if (lowLight && !torchOn && !autoTorchOnLowLight &&
                    rig.camera?.cameraInfo?.hasFlashUnit() == true
                ) {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FlashlightOff, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr("太暗了，開手電筒看得更清", lang),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = {
                                Feedback.lightTap(context)
                                manualTorch(true)
                            }) { Text(tr("開啟", lang)) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                // Most-recent-entry strip: newest history row, one tap
                // opens it (scan → result page, create → code view),
                // exactly like tapping the row on the history page.
                // No history yet means no strip at all.
                val latest = latestEntry
                if (latest != null) {
                    val summary = remember(latest, lang) {
                        com.tuxunqr.android.data.RecentHistoryLogic.summaryFor(
                            latest,
                            java.text.SimpleDateFormat(
                                "MM-dd HH:mm", java.util.Locale.getDefault()
                            ).format(java.util.Date(latest.timestamp))
                        , lang)
                    }
                    if (summary != null) {
                        Card(
                            onClick = {
                                Feedback.lightTap(context)
                                onOpenLatest(latest)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor =
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (summary.kind ==
                                        com.tuxunqr.android.data.HistoryEntry.KIND_CREATE
                                    ) {
                                        Icons.Filled.Create
                                    } else {
                                        Icons.Filled.QrCodeScanner
                                    },
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        summary.contentPreview,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        summary.metaLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.Filled.ChevronRight,
                                    contentDescription = tr("打開最近一條", lang)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                if (continuous) {
                    BatchBar(
                        batch = batch,
                        expanded = batchExpanded,
                        onToggleExpand = { batchExpanded = !batchExpanded },
                        onDeleteItem = { item -> batch = batch.filterNot { it.id == item.id } },
                        onFinish = { finishBatch() },
                        onExport = exportBatch,
                        dedupeOnce = continuousDedupeOnce,
                        dedupSkipped = dedupSkipped
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (hasPermission && bindState == CameraBindState.Ready && rig.maxZoom > 1f) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = rig.zoom,
                            onValueChange = { setZoom(it) },
                            valueRange = 1f..rig.maxZoom,
                            colors = SliderDefaults.colors(
                                activeTrackColor = scanAccent,
                                thumbColor = scanAccent
                            ),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                .semantics { contentDescription = tr("掃描縮放", lang) }
                        )
                        // The readout is the CURRENT zoom (v1.0.102);
                        // it used to show the maximum, which read as
                        // if the camera were already zoomed in.
                        Text(
                            "${(rig.zoom * 10).roundToInt() / 10f}×",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                // One quiet row of round icon buttons with small
                // labels (v1.0.102): the four wide tonal capsules
                // were the loudest thing on the page. Same four
                // actions, same order, nothing removed.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    ScanControlButton(
                        icon = Icons.Filled.PhotoLibrary,
                        label = tr("相冊導入", lang),
                        onClick = openGallery
                    )
                    if (hasPermission) {
                        if (rig.camera?.cameraInfo?.hasFlashUnit() == true) {
                            ScanControlButton(
                                icon = if (torchOn) Icons.Filled.FlashlightOn
                                else Icons.Filled.FlashlightOff,
                                label = if (torchOn) tr("關手電筒", lang) else tr("手電筒", lang),
                                onClick = { manualTorch(!torchOn) }
                            )
                        }
                        ScanControlButton(
                            icon = Icons.Filled.Cameraswitch,
                            label = tr("切換", lang),
                            onClick = {
                                val nextFront = !useFrontCamera
                                useFrontCamera = nextFront
                                torchOn = false
                                autoTorch.reset()
                                onScanMemoryChange(continuous, nextFront)
                            }
                        )
                    }
                    ScanControlButton(
                        icon = Icons.Filled.History,
                        label = tr("歷史", lang),
                        onClick = onOpenHistory
                    )
                }
            }

            // The freeze layer sits above everything else on the
            // page: while it is up, the live controls are unreachable
            // and the only ways out are confirm, tap-elsewhere and
            // the system back gesture/button.
            frozen?.let { state ->
                FrozenLayer(
                    frozen = state,
                    onSelect = { index ->
                        frozen = state.copy(selectedIndex = index)
                        Feedback.lightTap(context)
                    },
                    onConfirm = { confirmFrozen() },
                    onCancel = { cancelFreeze() }
                )
            }

            // The gallery multi-code picker sits above the live
            // controls like the freeze layer; the two never coexist
            // (the picker comes only from the gallery launcher, the
            // freeze only from the camera).
            galleryPick?.let { pick ->
                MultiCodePickLayer(
                    bitmap = pick.bitmap,
                    codes = pick.codes,
                    onPick = { code ->
                        galleryPick = null
                        handleDecoded(code, immediate = true)
                    },
                    onCancel = { galleryPick = null }
                )
            }
        }

        gallerySummary?.let { summary ->
            AlertDialog(
                onDismissRequest = { gallerySummary = null },
                title = { Text(tr("導入結果", lang)) },
                text = {
                    Column {
                        Text(
                            buildString {
                                append(tr("共 %s 張圖，識別到 %s 條", lang).format(summary.total, summary.kept.size))
                                if (summary.duplicates > 0) {
                                    append(tr("，重複 %s 張已跳過", lang).format(summary.duplicates))
                                }
                                if (summary.notFound > 0) {
                                    append(tr("，%s 張沒找到碼", lang).format(summary.notFound))
                                }
                                if (galleryGateSkipped > 0) {
                                    append(
                                        tr("，其中 %s 條這批已掃過、", lang).format(galleryGateSkipped) +
                                            tr("按「同一條碼只記一次」跳過", lang)
                                    )
                                }
                                if (summary.kept.isEmpty()) {
                                    append(tr("。換幾張清楚一點的圖再試試。", lang))
                                } else {
                                    append(tr("。點任意一條查看結果。", lang))
                                }
                            }
                        )
                        if (summary.kept.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(summary.kept) { item ->
                                Card(
                                    onClick = {
                                        Feedback.lightTap(context)
                                        gallerySummary = null
                                        onOpenResult(item)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            item.text.replace("\n", " "),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            com.tuxunqr.android.qr.FormatNames
                                                .displayName(item.format, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { gallerySummary = null }) { Text(tr("完成", lang)) }
                }
            )
        }

        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Text(tr("結束連續掃描？", lang)) },
                text = { Text(tr("這一批量了 %s 件，還沒存進歷史。", lang).format(batch.size)) },
                confirmButton = {
                    Button(onClick = {
                        confirmExit = false
                        finishBatch()
                    }) { Text(tr("保存並結束", lang)) }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            confirmExit = false
                            batch = emptyList()
                            dedupGate.reset()
                            dedupSkipped = 0
                            onBack()
                        }) { Text(tr("放棄這批", lang)) }
                        TextButton(onClick = { confirmExit = false }) { Text(tr("繼續掃", lang)) }
                    }
                }
            )
        }
    }

    @Composable
    fun ExpressiveScanLayout() {
        MaterialExpressiveTheme(
            colorScheme = MaterialTheme.colorScheme,
            motionScheme = MotionScheme.expressive()
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().background(Color.Black)
            ) {
                // Landscape: controls move to a side column so they never
                // cover the viewfinder; portrait keeps the bottom layout.
                val landscape = com.tuxunqr.android.qr.LayoutLogic
                    .isLandscape(maxWidth.value.toInt(), maxHeight.value.toInt())
                val effectiveFrameDp = com.tuxunqr.android.qr.LayoutLogic
                    .scanFrameDp(viewfinderSizeDp, maxHeight.value.toInt(), landscape)
                if (hasPermission) {
                    CameraPreview(
                        rig = rig,
                        lifecycleOwner = lifecycleOwner,
                        selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                        else CameraSelector.DEFAULT_BACK_CAMERA,
                        bindKey = bindKey,
                        torchOn = torchOn,
                        enabled = continuous ||
                            (successCode == null && frozen == null && !freezePending),
                        invertScan = invertScan,
                        powerSaveScan = powerSaveScan,
                        onBindState = { bindState = it },
                        onLuminance = { avg ->
                            lowLight = lowLightTracker.record(avg)
                            if (autoTorchOnLowLight &&
                                rig.camera?.cameraInfo?.hasFlashUnit() == true
                            ) {
                                when (autoTorch.onSample(lowLight)) {
                                    com.tuxunqr.android.qr.AutoTorchLogic.Action.TURN_ON ->
                                        torchOn = true
                                    com.tuxunqr.android.qr.AutoTorchLogic.Action.TURN_OFF ->
                                        torchOn = false
                                    com.tuxunqr.android.qr.AutoTorchLogic.Action.NONE -> Unit
                                }
                            }
                        },
                        onFrameDecoded = { capture ->
                            val code = capture.code
                            if (code != null) {
                                if (continuous) {
                                    // Continuous mode keeps the direct
                                    // flow: the batch bar is its
                                    // confirmation point (design card).
                                    handleDecoded(code)
                                } else {
                                    beginFreeze(capture)
                                }
                            }
                        }
                    )
                    // Gesture layer: pinch to zoom, tap to focus.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(rig.camera) {
                                detectTransformGestures { _, _, zoomChange, _ ->
                                    if (zoomChange != 1f) setZoom(rig.zoom * zoomChange)
                                }
                            }
                            .pointerInput(rig.camera) {
                                detectTapGestures { offset -> focusAt(offset) }
                            }
                    )
                    ScanOverlay(
                        success = successCode != null || flashItem != null,
                        frameSizeDp = effectiveFrameDp,
                        landscape = landscape
                    )
                    focusMarker?.let { (offset, key) ->
                        // The v1.0.1 spec: the ring springs in and fades
                        // out over its one second. The old wiring animated
                        // a float whose target was a constant 1f — initial
                        // value equals target, so the spring never ran and
                        // the ring popped in and out statically (the
                        // v1.0.44 audit moved the scale to this outer box
                        // believing the animation was live; it was not —
                        // corrected in the v1.0.186 motion audit). Two
                        // Animatables keyed on the tap restart per tap.
                        val ringScale = remember(key) {
                            androidx.compose.animation.core.Animatable(1.3f)
                        }
                        val ringAlpha = remember(key) {
                            androidx.compose.animation.core.Animatable(1f)
                        }
                        LaunchedEffect(key) {
                            ringScale.animateTo(
                                1f,
                                androidx.compose.animation.core.spring(
                                    dampingRatio = androidx.compose.animation.core
                                        .Spring.DampingRatioMediumBouncy,
                                    stiffness = androidx.compose.animation.core
                                        .Spring.StiffnessMedium
                                )
                            )
                        }
                        LaunchedEffect(key) {
                            delay(700)
                            ringAlpha.animateTo(
                                0f,
                                androidx.compose.animation.core.tween(300)
                            )
                        }
                        // White ring plus a thin dark outline, so the ring
                        // reads against bright scenes too (v1.0.44 audit).
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (offset.x - 38.dp.toPx()).roundToInt(),
                                        (offset.y - 38.dp.toPx()).roundToInt()
                                    )
                                }
                                .size(76.dp)
                                .scale(ringScale.value)
                                .alpha(ringAlpha.value)
                                .border(1.dp, Color.Black.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                        }
                    }
                    // Contrast scrims (v1.0.44 audit): the white labels sit
                    // directly on the camera image, and the overlay's 45%
                    // dim alone leaves them at ~3.4:1 over a white scene —
                    // fine for big titles, short of AA for body text. One
                    // more gradient layer at the top and at the controls
                    // edge brings the worst case to ~9.4:1. Plain background
                    // boxes: they never intercept gestures.
                    Box(
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.5f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    if (landscape) {
                        Box(
                            modifier = Modifier.align(Alignment.CenterEnd)
                                .fillMaxHeight().width(380.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.5f)
                                        )
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .fillMaxWidth().height(300.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.5f)
                                        )
                                    )
                                )
                        )
                    }
                    // Rotating no-hit hints (v1.0.127): one plain sentence
                    // in a pill under the viewfinder once the wait runs
                    // long. Pure display — gated off while a freeze or
                    // the success beat owns the screen and while the
                    // camera-failed card is up. Darkness is not one of
                    // the rotating hints: the dedicated low-light card
                    // (with its own torch button) already says so the
                    // moment the scene goes dark — a DARK branch here
                    // used to exist, but its condition could never hold
                    // (v1.0.215) and was removed.
                    val currentHint = if (frozen == null && !freezePending &&
                        successCode == null &&
                        bindState !is CameraBindState.Failed
                    ) {
                        com.tuxunqr.android.qr.ScanHintLogic.hintAt(
                            hintNowMs - lastHitAtMs
                        )
                    } else {
                        null
                    }
                    Box(
                        modifier = Modifier.align(Alignment.Center)
                            .offset(
                                // The pill belongs to the frame: in
                                // landscape the frame centres beside the
                                // side rail, not on the window (v1.0.185).
                                x = com.tuxunqr.android.qr.LayoutLogic
                                    .frameCenterOffsetDp(
                                        maxWidth.value.toInt(),
                                        effectiveFrameDp,
                                        landscape
                                    ).dp,
                                y = (effectiveFrameDp / 2 + 30).dp
                            )
                    ) {
                        AnimatedContent(
                            targetState = currentHint,
                            transitionSpec = {
                                fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                            },
                            label = "scanHint"
                        ) { hint ->
                            if (hint != null) {
                                Text(
                                    tr(com.tuxunqr.android.qr.ScanHintLogic.text(hint), lang),
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .background(
                                            Color.Black.copy(alpha = 0.55f),
                                            RoundedCornerShape(999.dp)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    if (bindState is CameraBindState.Failed) {
                        CameraFailedCard(
                            expressive = true,
                            reason = (bindState as CameraBindState.Failed).reason,
                            onRetry = {
                                bindState = CameraBindState.Binding
                                bindKey++
                            },
                            onGallery = openGallery
                        )
                    }
                } else {
                    NoPermissionContent(
                        expressive = true,
                        requestedOnce = requestedOnce,
                        onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        },
                        onGallery = openGallery
                    )
                }

                // Top bar over the preview: back + title only
                // (v1.0.321). The continuous-scan switch used to
                // share this row with the title — back + big title
                // + label + Switch in one row crowded narrow
                // screens — so it moved down into the bottom
                // controls zone, next to the batch bar it controls.
                // The fixed
                // 40dp top padding became the real status-bar inset plus
                // a small gap (v1.0.102): 40dp overshot on short status
                // bars and undershot on tall ones.
                ExpressiveScanEnter(0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 4.dp, start = 8.dp, end = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                Feedback.lightTap(context)
                                if (continuous && batch.isNotEmpty() && !continuousAutoSave) {
                                    confirmExit = true
                                } else {
                                    onBack()
                                }
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = tr("返回", lang),
                                    tint = Color.White
                                )
                            }
                            Text(
                                tr("識別QR", lang),
                                style = MaterialTheme.typography.titleLargeEmphasized,
                                color = Color.White
                            )
                        }
                    }
                }

                // Bottom area (portrait) / side column (landscape):
                // info cards scroll, controls stay fixed (v1.0.321).
                // The info zone (snackbar, low-light card, latest
                // strip, batch bar) scrolls above; the controls zone
                // (continuous toggle, zoom slider, four round
                // buttons) is pinned to the bottom edge so it never
                // scrolls away on short screens. Seams are one
                // rhythm: 12dp between blocks, 16dp between zones.
                ExpressiveScanEnter(
                    1,
                    modifier = if (landscape) {
                        Modifier
                            .align(Alignment.CenterEnd)
                            .width(com.tuxunqr.android.qr.LayoutLogic.SCAN_SIDE_RAIL_DP.dp)
                            .fillMaxHeight()
                    } else {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight()
                    }
                ) {
                    Column(
                        modifier = if (landscape) {
                            Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Info zone: scrolls when the cards outgrow
                        // the space; short content sits on the
                        // controls zone, not at the top.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SnackbarHost(snackbar)
                            Spacer(Modifier.height(12.dp))
                            if (lowLight && !torchOn && !autoTorchOnLowLight &&
                                rig.camera?.cameraInfo?.hasFlashUnit() == true
                            ) {
                                Card(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.FlashlightOff, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            tr("太暗了，開手電筒看得更清", lang),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        TextButton(onClick = {
                                            Feedback.lightTap(context)
                                            manualTorch(true)
                                        }, shapes = ButtonDefaults.shapes()) { Text(tr("開啟", lang)) }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                            // Most-recent-entry strip: newest history row, one tap
                            // opens it (scan → result page, create → code view),
                            // exactly like tapping the row on the history page.
                            // No history yet means no strip at all.
                            val latest = latestEntry
                            if (latest != null) {
                                val summary = remember(latest, lang) {
                                    com.tuxunqr.android.data.RecentHistoryLogic.summaryFor(
                                        latest,
                                        java.text.SimpleDateFormat(
                                            "MM-dd HH:mm", java.util.Locale.getDefault()
                                        ).format(java.util.Date(latest.timestamp))
                                    , lang)
                                }
                                if (summary != null) {
                                    Card(
                                        onClick = {
                                            Feedback.lightTap(context)
                                            onOpenLatest(latest)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.extraLarge,
                                        colors = CardDefaults.cardColors(
                                            containerColor =
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                if (summary.kind ==
                                                    com.tuxunqr.android.data.HistoryEntry.KIND_CREATE
                                                ) {
                                                    Icons.Filled.Create
                                                } else {
                                                    Icons.Filled.QrCodeScanner
                                                },
                                                contentDescription = null
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    summary.contentPreview,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    summary.metaLine,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                Icons.Filled.ChevronRight,
                                                contentDescription = tr("打開最近一條", lang)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                }
                            }
                            if (continuous) {
                                BatchBar(
                                    batch = batch,
                                    expressive = true,
                                    expanded = batchExpanded,
                                    onToggleExpand = { batchExpanded = !batchExpanded },
                                    onDeleteItem = { item -> batch = batch.filterNot { it.id == item.id } },
                                    onFinish = { finishBatch() },
                                    onExport = exportBatch,
                                    dedupeOnce = continuousDedupeOnce,
                                    dedupSkipped = dedupSkipped
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        // Controls zone: pinned to the bottom edge,
                        // never scrolls. The continuous-scan toggle
                        // moved here from the top bar (v1.0.321):
                        // label + Switch, same wiring, next to the
                        // batch bar it controls.
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("連續掃描", lang), color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.weight(1f))
                                Switch(
                                    checked = continuous,
                                    modifier = Modifier.semantics {
                                        contentDescription = tr("連續掃描", lang)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = scanAccent
                                    ),
                                    onCheckedChange = { on ->
                                        Feedback.lightTap(context)
                                        continuous = on
                                        onScanMemoryChange(on, useFrontCamera)
                                        if (!on) {
                                            batch = emptyList()
                                            dedupGate.reset()
                                            dedupSkipped = 0
                                            batchExpanded = false
                                        }
                                    }
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            if (hasPermission && bindState == CameraBindState.Ready && rig.maxZoom > 1f) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Slider(
                                        value = rig.zoom,
                                        onValueChange = { setZoom(it) },
                                        valueRange = 1f..rig.maxZoom,
                                        colors = SliderDefaults.colors(
                                            activeTrackColor = scanAccent,
                                            thumbColor = scanAccent
                                        ),
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                            .semantics { contentDescription = tr("掃描縮放", lang) }
                                    )
                                    // The readout is the CURRENT zoom (v1.0.102);
                                    // it used to show the maximum, which read as
                                    // if the camera were already zoomed in.
                                    Text(
                                        "${(rig.zoom * 10).roundToInt() / 10f}×",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                            }
                            // One quiet row of round icon buttons with small
                            // labels (v1.0.102): the four wide tonal capsules
                            // were the loudest thing on the page. Same four
                            // actions, same order, nothing removed.
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Top
                            ) {
                                ExpressiveScanControlButton(
                                    icon = Icons.Filled.PhotoLibrary,
                                    label = tr("相冊導入", lang),
                                    onClick = openGallery
                                )
                                if (hasPermission) {
                                    if (rig.camera?.cameraInfo?.hasFlashUnit() == true) {
                                        ExpressiveScanControlButton(
                                            icon = if (torchOn) Icons.Filled.FlashlightOn
                                            else Icons.Filled.FlashlightOff,
                                            label = if (torchOn) tr("關手電筒", lang) else tr("手電筒", lang),
                                            onClick = { manualTorch(!torchOn) }
                                        )
                                    }
                                    ExpressiveScanControlButton(
                                        icon = Icons.Filled.Cameraswitch,
                                        label = tr("切換", lang),
                                        onClick = {
                                            val nextFront = !useFrontCamera
                                            useFrontCamera = nextFront
                                            torchOn = false
                                            autoTorch.reset()
                                            onScanMemoryChange(continuous, nextFront)
                                        }
                                    )
                                }
                                ExpressiveScanControlButton(
                                    icon = Icons.Filled.History,
                                    label = tr("歷史", lang),
                                    onClick = onOpenHistory
                                )
                            }
                        }
                    }
                }

                // The freeze layer sits above everything else on the
                // page: while it is up, the live controls are unreachable
                // and the only ways out are confirm, tap-elsewhere and
                // the system back gesture/button.
                frozen?.let { state ->
                    FrozenLayer(
                        frozen = state,
                        onSelect = { index ->
                            frozen = state.copy(selectedIndex = index)
                            Feedback.lightTap(context)
                        },
                        onConfirm = { confirmFrozen() },
                        onCancel = { cancelFreeze() }
                    )
                }

                // The gallery multi-code picker sits above the live
                // controls like the freeze layer; the two never coexist
                // (the picker comes only from the gallery launcher, the
                // freeze only from the camera).
                galleryPick?.let { pick ->
                    MultiCodePickLayer(
                        bitmap = pick.bitmap,
                        codes = pick.codes,
                        onPick = { code ->
                            galleryPick = null
                            handleDecoded(code, immediate = true)
                        },
                        onCancel = { galleryPick = null }
                    )
                }
            }

            gallerySummary?.let { summary ->
                AlertDialog(
                    onDismissRequest = { gallerySummary = null },
                    shape = MaterialTheme.shapes.extraLarge,
                    title = { Text(tr("導入結果", lang), style = MaterialTheme.typography.titleLargeEmphasized) },
                    text = {
                        Column {
                            Text(
                                buildString {
                                    append(tr("共 %s 張圖，識別到 %s 條", lang).format(summary.total, summary.kept.size))
                                    if (summary.duplicates > 0) {
                                        append(tr("，重複 %s 張已跳過", lang).format(summary.duplicates))
                                    }
                                    if (summary.notFound > 0) {
                                        append(tr("，%s 張沒找到碼", lang).format(summary.notFound))
                                    }
                                    if (galleryGateSkipped > 0) {
                                        append(
                                            tr("，其中 %s 條這批已掃過、", lang).format(galleryGateSkipped) +
                                                tr("按「同一條碼只記一次」跳過", lang)
                                        )
                                    }
                                    if (summary.kept.isEmpty()) {
                                        append(tr("。換幾張清楚一點的圖再試試。", lang))
                                    } else {
                                        append(tr("。點任意一條查看結果。", lang))
                                    }
                                }
                            )
                            if (summary.kept.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(summary.kept) { item ->
                                    Card(
                                        onClick = {
                                            Feedback.lightTap(context)
                                            gallerySummary = null
                                            onOpenResult(item)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = MaterialTheme.shapes.extraLarge,
                                        colors = CardDefaults.cardColors(
                                            containerColor =
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                item.text.replace("\n", " "),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                com.tuxunqr.android.qr.FormatNames
                                                    .displayName(item.format, lang),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = { gallerySummary = null }, shapes = ButtonDefaults.shapes()) { Text(tr("完成", lang)) }
                    }
                )
            }

            if (confirmExit) {
                AlertDialog(
                    onDismissRequest = { confirmExit = false },
                    shape = MaterialTheme.shapes.extraLarge,
                    title = { Text(tr("結束連續掃描？", lang), style = MaterialTheme.typography.titleLargeEmphasized) },
                    text = { Text(tr("這一批量了 %s 件，還沒存進歷史。", lang).format(batch.size)) },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmExit = false
                                finishBatch()
                            },
                            shapes = ButtonDefaults.shapes()
                        ) { Text(tr("保存並結束", lang)) }
                    },
                    dismissButton = {
                        Row {
                            TextButton(onClick = {
                                confirmExit = false
                                batch = emptyList()
                                dedupGate.reset()
                                dedupSkipped = 0
                                onBack()
                            }, shapes = ButtonDefaults.shapes()) { Text(tr("放棄這批", lang)) }
                            TextButton(onClick = { confirmExit = false }, shapes = ButtonDefaults.shapes()) { Text(tr("繼續掃", lang)) }
                        }
                    }
                )
            }
        }
    }

    if (uiStyle == UiStyle.EXPRESSIVE) {
        ExpressiveScanLayout()
    } else {
        ClassicScanLayout()
    }
}

/** A confirmed single-mode hit, frozen for the user to confirm. */
private data class FrozenScan(
    val bitmap: android.graphics.Bitmap,
    val imageWidth: Int,
    val imageHeight: Int,
    val codes: List<DecodedCode>,
    val selectedIndex: Int
)

/**
 * Build the frozen frame off the UI thread (v1.0.102): run the
 * multi-code decode on the confirming frame, then rotate (and,
 * for the front camera, mirror) the Y plane into the upright
 * orientation the preview shows, carrying every code's result
 * points through the same transforms. The multi-decode only
 * replaces the single marker when it re-finds the confirmed
 * code among two or more — otherwise the freeze shows exactly
 * the confirmed code, never a stranger.
 */
private fun buildFrozenFrame(
    capture: QrAndroid.FrameCapture,
    confirmed: DecodedCode,
    frontCamera: Boolean
): FrozenScan? {
    return try {
        // Multi first pass is the native engine's (v1.0.111):
        // one pass, every code, positions included. The Java
        // multi-reader runs when the native list cannot be the
        // one (too short, or the confirmed code not in it).
        val cppMulti = com.tuxunqr.android.qr.ZxingCppEngine
            .decodeYPlaneMulti(
                capture.yPlane, capture.width, capture.height
            )
        val multi = if (cppMulti.size >= 2 && cppMulti.any {
                it.text == confirmed.text && it.format == confirmed.format
            }
        ) {
            cppMulti
        } else {
            com.tuxunqr.android.qr.QrCodec.decodeMultipleFromYPlane(
                capture.yPlane, capture.width, capture.height,
                tryInverted = true
            )
        }
        val codes = if (multi.size >= 2 && multi.any {
                it.text == confirmed.text && it.format == confirmed.format
            }
        ) {
            multi
        } else {
            listOf(confirmed)
        }
        var points = codes.map { it.points }
        var bytes = capture.yPlane
        var width = capture.width
        var height = capture.height
        // rotationDegrees is how far the sensor frame sits
        // clockwise from upright; undo it with that many
        // counter-clockwise quarter turns.
        val cwTurns = ((capture.rotationDegrees / 90) % 4 + 4) % 4
        val ccwTurns = (4 - cwTurns) % 4
        repeat(ccwTurns) {
            val rotated = com.tuxunqr.android.qr.FrameRotation
                .rotateCounterClockwise(bytes, width, height)
            points = points.map { list ->
                list.map { (x, y) ->
                    com.tuxunqr.android.qr.FreezeGeometry
                        .rotateCcwPoint(x, y, width, height, 1)
                }
            }
            bytes = rotated.bytes
            width = rotated.width
            height = rotated.height
        }
        if (frontCamera) {
            val flipped = com.tuxunqr.android.qr.FrameFlip
                .flipHorizontal(bytes, width, height)
            points = points.map { list ->
                list.map { (x, y) ->
                    com.tuxunqr.android.qr.FreezeGeometry
                        .flipX(x, width) to y
                }
            }
            bytes = flipped.bytes
            width = flipped.width
            height = flipped.height
        }
        val bitmap = QrAndroid.yPlaneToBitmap(bytes, width, height)
        val finalCodes = codes.mapIndexed { index, code ->
            if (points[index] == code.points) {
                code
            } else {
                code.copy(points = points[index])
            }
        }
        val selected = finalCodes.indexOfFirst {
            it.text == confirmed.text && it.format == confirmed.format
        }.coerceAtLeast(0)
        FrozenScan(bitmap, width, height, finalCodes, selected)
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun FrozenLayer(
    frozen: FrozenScan,
    onSelect: (Int) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val lang = LocalAppLanguage.current
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color.Black)
    ) {
        val containerW = maxWidth.value
        val containerH = maxHeight.value
        Image(
            bitmap = frozen.bitmap.asImageBitmap(),
            contentDescription = tr("定格畫面", lang),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // A tap anywhere else cancels; the markers and the
        // confirm button are composed later, so they take
        // their taps first.
        Box(
            modifier = Modifier.fillMaxSize().pointerInput(frozen) {
                detectTapGestures { onCancel() }
            }
        )
        frozen.codes.forEachIndexed { index, code ->
            val centre = com.tuxunqr.android.qr.FreezeGeometry.centerOf(
                code.points, frozen.imageWidth, frozen.imageHeight
            )
            val screen = com.tuxunqr.android.qr.FreezeGeometry.imageToContainer(
                centre.first, centre.second,
                frozen.imageWidth, frozen.imageHeight,
                containerW, containerH
            )
            val selected = index == frozen.selectedIndex
            val markerSize = if (selected) 40.dp else 32.dp
            // The touch target is a 48dp box around the visual
            // circle (v1.0.118): the circle itself stays 32/40dp,
            // but fingers and screen readers get the full
            // minimum target, and each marker announces which
            // code it is instead of every marker saying the same
            // thing.
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (screen.first.dp.toPx() - 48.dp.toPx() / 2)
                                .roundToInt(),
                            (screen.second.dp.toPx() - 48.dp.toPx() / 2)
                                .roundToInt()
                        )
                    }
                    .size(48.dp)
                    .clickable { onSelect(index) }
                    .semantics {
                        contentDescription =
                            com.tuxunqr.android.qr.FreezeGeometry
                                .markerContentDescription(
                                    index,
                                    frozen.codes.size,
                                    com.tuxunqr.android.qr.FormatNames
                                        .displayName(code.format, lang),
                                    selected
                                , lang)
                        this.selected = selected
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(markerSize)
                        .background(Color(com.tuxunqr.android.qr.ScanOverlayLogic.SUCCESS_GREEN_ARGB.toInt()), CircleShape)
                        .border(
                            if (selected) 3.dp else 2.dp,
                            Color.White,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier.size(10.dp)
                                .background(Color.White, CircleShape)
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val selectedCode = frozen.codes[frozen.selectedIndex]
            Text(
                selectedCode.text.replace("\n", " ").take(60),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(
                        Color.Black.copy(alpha = 0.55f),
                        MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                tr(com.tuxunqr.android.qr.FormatNames.displayName(selectedCode.format), lang),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .background(
                        Color.Black.copy(alpha = 0.55f),
                        MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .background(Color.White, CircleShape)
                    .clickable { onConfirm() }
                    .semantics { contentDescription = tr("確認", lang) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color(com.tuxunqr.android.qr.ScanOverlayLogic.SUCCESS_GREEN_ARGB.toInt()),
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                tr("點畫面其他地方取消", lang),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .background(
                        Color.Black.copy(alpha = 0.55f),
                        MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * One staggered entrance block for the expressive scan page
 * (reworked v1.0.279 for the collapse): same look as before —
 * fade in plus a short rise, 300ms, 60ms more delay per block,
 * runs once when the scan page appears — but collapse-proof.
 * The old version drove the entrance through AnimatedVisibility
 * + MutableTransitionState, which folds to zero height after a
 * state change (.274 theme-page lesson, .275 fix). This version
 * lays the content out at full size always and only animates
 * drawing: an Animatable progress drives alpha and a
 * graphicsLayer rise, so even if the animation re-runs the layout
 * can only fade in again, never collapse. The camera preview
 * itself is never wrapped — it must appear instantly.
 */
@Composable
private fun ExpressiveScanEnter(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(300, delayMillis = index * 60))
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * size.height.toFloat() / 4f
        }
    ) {
        content()
    }
}

/**
 * Expressive press scale (v1.0.267, Beta sample): 0.97 with an
 * expressive spring, used only by the new scan layout. The scan
 * page's classic control button has no press scale; this helper
 * is not shared with it.
 */
@Composable
private fun rememberScanExpressivePressScale(
    interactionSource: MutableInteractionSource
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scanExpressivePressScale"
    )
    return scale
}

/**
 * Expressive version of the bottom control: same icon, label and
 * callback as the classic button, but with the expressive 0.97
 * press scale. The classic button is untouched.
 */
@Composable
private fun ExpressiveScanControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberScanExpressivePressScale(interactionSource)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = {
                Feedback.lightTap(context)
                onClick()
            },
            interactionSource = interactionSource,
            modifier = Modifier.size(52.dp).graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            shape = CircleShape
        ) {
            // The text label under the button is a sibling, not
            // part of the button's semantics — without this the
            // button announced nothing at all (v1.0.118).
            Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** One bottom control: a round tonal icon button with a small
 *  label under it (v1.0.102 visual simplification). */
@Composable
private fun ScanControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = {
                Feedback.lightTap(context)
                onClick()
            },
            modifier = Modifier.size(52.dp),
            shape = CircleShape
        ) {
            // The text label under the button is a sibling, not
            // part of the button's semantics — without this the
            // button announced nothing at all (v1.0.118).
            Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun BatchBar(
    batch: List<BatchItem>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDeleteItem: (BatchItem) -> Unit,
    onFinish: () -> Unit,
    onExport: (String) -> Unit,
    dedupeOnce: Boolean = false,
    dedupSkipped: Int = 0,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var showExportDialog by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = if (expressive) MaterialTheme.shapes.extraLarge
        else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Accessibility (v1.0.219): the label and the count
                // badge are one stop — a bare badge number reads
                // as a context-free "3". The expand / finish /
                // export buttons sit outside this group, so merging
                // here swallows nothing actionable.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.semantics(mergeDescendants = true) {
                        contentDescription =
                            tr("本批已掃", lang) + " " + batch.size
                    }
                ) {
                    Text(
                        tr("本批已掃", lang),
                        style = if (expressive) MaterialTheme.typography.titleMediumEmphasized
                        else MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.width(8.dp))
                    Badge { Text("${batch.size}") }
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        Feedback.lightTap(context)
                        onToggleExpand()
                    },
                    enabled = batch.isNotEmpty(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(if (expanded) tr("收起", lang) else tr("展開", lang))
                }
                val onFinishTap = {
                    Feedback.lightTap(context)
                    onFinish()
                }
                if (expressive) {
                    Button(
                        onClick = onFinishTap,
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(tr("完成", lang))
                    }
                } else {
                    Button(
                        onClick = onFinishTap,
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(tr("完成", lang))
                    }
                }
            }
            // Per-format counts (real data, recomputed as items come
            // and go) plus this batch's export entry. An empty batch
            // shows no stats line and a disabled export button.
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Language is a remember key (v1.0.206): the stats
                // line is translated text, so switching language
                // with a batch open must recompute it instead of
                // leaving the old language on screen.
                val statsText = remember(batch, lang) {
                    com.tuxunqr.android.qr.BatchStatsLogic.summaryText(
                        batch.map { it.format }, lang
                    )
                }
                if (statsText.isNotEmpty()) {
                    Text(
                        statsText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                TextButton(
                    onClick = {
                        Feedback.lightTap(context)
                        showExportDialog = true
                    },
                    enabled = batch.isNotEmpty(),
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(tr("導出本批", lang))
                }
            }
            // Dedupe-once hint (v1.0.75): a quiet line, only
            // while the habit is on and something was actually
            // skipped — no snackbar, scanning is never blocked.
            if (dedupeOnce && dedupSkipped > 0) {
                Text(
                    tr("同一條碼只記一次，已跳過重複 %s 次", lang).format(dedupSkipped),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded && batch.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)
                ) {
                    items(batch, key = { it.id }) { item ->
                        Row(
                            // New items animate in like history
                            // rows do (the v1.0.1 spec asked for
                            // animateItem on this list too; it was
                            // only ever wired on the history list —
                            // v1.0.186 motion audit).
                            modifier = Modifier.animateItem()
                                .fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.text.replace("\n", " "),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    tr(com.tuxunqr.android.qr.FormatNames.displayName(item.format), lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                Feedback.lightTap(context)
                                onDeleteItem(item)
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = tr("刪除這一條", lang))
                            }
                        }
                    }
                }
            }
        }
    }
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(tr("導出本批", lang), style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text(tr("把這一批量到的 %s 條存成文件，格式、內容、時間都帶上。", lang).format(batch.size)) },
            confirmButton = {
                TextButton(onClick = {
                    showExportDialog = false
                    onExport("txt")
                }, shapes = ButtonDefaults.shapes()) { Text("TXT") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showExportDialog = false
                        onExport("csv")
                    }, shapes = ButtonDefaults.shapes()) { Text("CSV") }
                    TextButton(onClick = { showExportDialog = false }, shapes = ButtonDefaults.shapes()) { Text(tr("取消", lang)) }
                }
            }
        )
    }
}

@Composable
private fun CameraFailedCard(
    reason: String,
    onRetry: () -> Unit,
    onGallery: () -> Unit,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = if (expressive) MaterialTheme.shapes.extraLarge
            else MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(tr("相機打不開", lang), style = if (expressive) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("相機沒能啟動（%s）。可以再試一次，或者先從相冊導入圖片識別。", lang).format(reason),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                if (expressive) {
                    Button(
                        onClick = {
                            Feedback.lightTap(context)
                            onRetry()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shapes = ButtonDefaults.shapes()
                    ) { Text(tr("重試", lang)) }
                } else {
                    Button(
                        onClick = {
                            Feedback.lightTap(context)
                            onRetry()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text(tr("重試", lang)) }
                }
                Spacer(Modifier.height(8.dp))
                if (expressive) {
                    FilledTonalButton(
                        onClick = {
                            Feedback.lightTap(context)
                            onGallery()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shapes = ButtonDefaults.shapes()
                    ) { Text(tr("從相冊導入", lang)) }
                } else {
                    FilledTonalButton(
                        onClick = {
                            Feedback.lightTap(context)
                            onGallery()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) { Text(tr("從相冊導入", lang)) }
                }
            }
        }
    }
}

@Composable
private fun NoPermissionContent(
    requestedOnce: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onGallery: () -> Unit,
    expressive: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val permanentlyDenied = requestedOnce && activity != null &&
        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = if (expressive) MaterialTheme.shapes.extraLarge
            else MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(tr("需要相機權限", lang), style = if (expressive) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("掃描要用相機對著 QR 碼。畫面只在本機識別，不上傳、不保存，放心授權。\n", lang) +
                        tr("不想給相機權限也沒關係，可以從相冊導入圖片識別。", lang),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                if (permanentlyDenied) {
                    if (expressive) {
                        Button(
                            onClick = {
                                Feedback.lightTap(context)
                                onOpenSettings()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(tr("去系統設置開啟", lang))
                        }
                    } else {
                        Button(
                            onClick = {
                                Feedback.lightTap(context)
                                onOpenSettings()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) {
                            Text(tr("去系統設置開啟", lang))
                        }
                    }
                } else {
                    if (expressive) {
                        Button(
                            onClick = {
                                Feedback.lightTap(context)
                                onRequest()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(tr("授予相機權限", lang))
                        }
                    } else {
                        Button(
                            onClick = {
                                Feedback.lightTap(context)
                                onRequest()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = MaterialTheme.shapes.extraLarge
                        ) {
                            Text(tr("授予相機權限", lang))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (expressive) {
                    FilledTonalButton(
                        onClick = {
                            Feedback.lightTap(context)
                            onGallery()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(tr("從相冊導入", lang))
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            Feedback.lightTap(context)
                            onGallery()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text(tr("從相冊導入", lang))
                    }
                }
            }
        }
    }
}

/** Await the camera provider without ever throwing out of the listener. */
private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { cont ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                if (cont.isActive) cont.resume(provider)
            } catch (e: Exception) {
                if (cont.isActive) cont.resumeWithException(e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

@Composable
private fun CameraPreview(
    rig: CameraRig,
    lifecycleOwner: LifecycleOwner,
    selector: CameraSelector,
    bindKey: Int,
    torchOn: Boolean,
    enabled: Boolean,
    invertScan: Boolean,
    powerSaveScan: Boolean = false,
    onBindState: (CameraBindState) -> Unit,
    onLuminance: (Int) -> Unit,
    onFrameDecoded: (QrAndroid.FrameCapture) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            // COMPATIBLE (TextureView) instead of the default
            // PERFORMANCE (SurfaceView): a SurfaceView lives on
            // its own SurfaceFlinger layer, outside the Compose
            // surface, so on the way back to the home page its
            // last camera frame outlived the page transition and
            // flashed over the home background (v1.0.102). A
            // TextureView draws into the app's own surface and
            // is destroyed with the page — no residue, no black
            // flash, no delayed back.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    rig.previewView = previewView
    val executor = remember { Executors.newSingleThreadExecutor() }
    // WeChat fallback executor + gate (v1.0.168): the native
    // model call can take seconds on noise-heavy frames, so it
    // runs on its own thread, at most one call in flight, and
    // its hits are posted back onto the analyzer executor.
    val wechatExecutor = remember { Executors.newSingleThreadExecutor() }
    val wechatGate = remember { com.tuxunqr.android.qr.WeChatCadenceGate() }
    val decodedRef = remember { mutableStateOf(onFrameDecoded) }
    decodedRef.value = onFrameDecoded
    val enabledRef = remember { mutableStateOf(enabled) }
    enabledRef.value = enabled
    val invertRef = remember { mutableStateOf(invertScan) }
    invertRef.value = invertScan
    val powerSaveRef = remember { mutableStateOf(powerSaveScan) }
    powerSaveRef.value = powerSaveScan
    // Power-save throttle (v1.0.38): consulted only when the
    // setting is on; off means every frame decodes, as before.
    val powerSaveThrottle = remember { com.tuxunqr.android.qr.PowerSaveThrottle() }
    // Cross-frame confirmation (v1.0.99): a raw decode hit is
    // only handed up once the same code has been decoded on
    // several consecutive decoded frames — periodic textures
    // (floor tiles, blinds) otherwise slip one-frame fake 1D
    // hits through. See ScanConfirmTracker for the measurements.
    val confirmTracker = remember { com.tuxunqr.android.qr.ScanConfirmTracker() }
    val luminanceRef = remember { mutableStateOf(onLuminance) }
    luminanceRef.value = onLuminance
    val frameCounter = remember { java.util.concurrent.atomic.AtomicLong(0) }
    val lastLuminanceMs = remember { java.util.concurrent.atomic.AtomicLong(0) }
    var providerRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(lifecycleOwner, selector, bindKey) {
        onBindState(CameraBindState.Binding)
        rig.camera = null
        powerSaveThrottle.reset()
        confirmTracker.reset()
        wechatGate.invalidate()
        try {
            val provider = awaitCameraProvider(context)
            providerRef = provider
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                // 720p frames decode noticeably faster than full-sensor
                // frames and are plenty for every supported symbology.
                .setTargetResolution(android.util.Size(1280, 720))
                .build()
            analysis.setAnalyzer(executor) { imageProxy ->
                // The analyzer thread must never let an exception
                // escape: an uncaught one kills the whole process.
                try {
                    if (enabledRef.value) {
                        val nowMs = System.currentTimeMillis()
                        // Power-save: idle stretches skip frames
                        // wholesale; the frame index only advances
                        // on frames that really decode, so the
                        // DecodePlan cadence counts attempts.
                        val mayDecode = !powerSaveRef.value ||
                            powerSaveThrottle.shouldDecode(nowMs)
                        if (mayDecode) {
                            val frameIndex = frameCounter.getAndIncrement()
                            val reportLuminance =
                                if (nowMs - lastLuminanceMs.get() >= 500) {
                                    lastLuminanceMs.set(nowMs)
                                    luminanceRef.value
                                } else {
                                    null
                                }
                            val capture = QrAndroid.decodeImageProxyWithFrame(
                                imageProxy,
                                invertRef.value,
                                frameIndex,
                                reportLuminance,
                                // Only the noise-cadence and
                                // wechat-cadence frames below read
                                // a miss frame's plane
                                // (synchronously, right here); hit
                                // frames always keep their own
                                // copy inside QrAndroid (v1.0.117).
                                retainFrame = frameIndex % 32L == 16L ||
                                    frameIndex % 16L == 8L
                            )
                            // Noise codes are invisible to the
                            // ZXing chain: every 32nd frame takes
                            // a sampler pass over the centre
                            // square instead (v1.0.109). The
                            // cadence is a multiple of the decode
                            // plan's 4-frame rhythm and inside
                            // the tracker's 64-frame gap budget,
                            // so two sampler hits 32 frames apart
                            // confirm exactly like two QR reads.
                            var hitCapture = capture
                            if (capture?.code == null && capture != null &&
                                frameIndex % 32L == 16L
                            ) {
                                val noise = QrAndroid.noiseFromYPlane(
                                    capture.yPlane,
                                    capture.width,
                                    capture.height
                                )
                                if (noise != null) {
                                    hitCapture = QrAndroid.FrameCapture(
                                        noise,
                                        capture.yPlane,
                                        capture.width,
                                        capture.height,
                                        capture.rotationDegrees
                                    )
                                }
                            }
                            // WeChat QRCode fallback (v1.0.167;
                            // async since v1.0.168): every 16th
                            // frame — offset from the noise
                            // cadence so the two passes never
                            // share a frame — a frame both ZXing
                            // engines missed is dispatched to the
                            // QR-only native model on its own
                            // executor. One call can take seconds
                            // on noise-heavy frames (measured on
                            // the shipped core), which must never
                            // stall this analyzer thread, so the
                            // cadence gate lets at most one call
                            // fly and the hit is posted back onto
                            // this executor, entering the
                            // confirmation gate in analyzer order
                            // with the dispatched frame as its
                            // capture. The 16-frame spacing sits
                            // inside the tracker's cadence budget,
                            // so two model hits confirm exactly
                            // like two ZXing hits; a single-frame
                            // model hit never reaches the result
                            // page, and a hit that lands after a
                            // reset is dropped as stale.
                            if (hitCapture?.code == null &&
                                capture != null &&
                                frameIndex % 16L == 8L
                            ) {
                                val token = wechatGate.tryDispatch()
                                if (token != null) {
                                    val plane = capture.yPlane
                                    val w = capture.width
                                    val h = capture.height
                                    val rot = capture.rotationDegrees
                                    try {
                                        wechatExecutor.execute {
                                            val wechatHit = try {
                                                QrAndroid.wechatFromYPlane(
                                                    plane, w, h
                                                )
                                            } catch (e: Exception) {
                                                null
                                            }
                                            try {
                                                executor.execute {
                                                    val current =
                                                        wechatGate.complete(token)
                                                    if (current &&
                                                        enabledRef.value &&
                                                        wechatHit != null
                                                    ) {
                                                        powerSaveThrottle
                                                            .onDecoded(
                                                                System
                                                                    .currentTimeMillis()
                                                            )
                                                        if (confirmTracker
                                                                .onFrame(
                                                                    wechatHit
                                                                ) != null
                                                        ) {
                                                            decodedRef.value(
                                                                QrAndroid
                                                                    .FrameCapture(
                                                                        wechatHit,
                                                                        plane,
                                                                        w,
                                                                        h,
                                                                        rot
                                                                    )
                                                            )
                                                        }
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                // Analyzer executor is
                                                // gone (page disposed);
                                                // the gate dies with
                                                // the page too.
                                            }
                                        }
                                    } catch (e: Exception) {
                                        wechatGate.complete(token)
                                    }
                                }
                            }
                            val rawHit = hitCapture?.code
                            if (rawHit != null) {
                                // Any raw hit — even one still
                                // being confirmed — means a code
                                // (or something code-like) is in
                                // view: the power-save throttle
                                // stays at full speed.
                                powerSaveThrottle.onDecoded(
                                    System.currentTimeMillis()
                                )
                            }
                            // The confirmation gate is the only
                            // road up: unconfirmed hits never reach
                            // the result page, history or feedback.
                            // The capture of the confirming frame
                            // travels with the code (v1.0.102): the
                            // freeze confirmation shows THIS frame.
                            if (confirmTracker.onFrame(rawHit) != null &&
                                hitCapture != null
                            ) {
                                decodedRef.value(hitCapture)
                            }
                        }
                    } else {
                        // Scanning is paused (e.g. a single-mode
                        // result is being shown): a half-counted
                        // candidate must not survive the pause.
                        confirmTracker.reset()
                        wechatGate.invalidate()
                    }
                } catch (e: Exception) {
                    // a bad frame is just a frame with no code in it
                } finally {
                    imageProxy.close()
                }
            }
            provider.unbindAll()
            val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            rig.camera = camera
            rig.zoom = 1f
            rig.maxZoom = 1f
            camera.cameraInfo.zoomState.observe(lifecycleOwner) { state ->
                if (state != null) {
                    rig.maxZoom = state.maxZoomRatio
                    rig.zoom = state.zoomRatio
                }
            }
            onBindState(CameraBindState.Ready)
        } catch (e: Exception) {
            rig.camera = null
            onBindState(
                CameraBindState.Failed(e.message ?: tr("相機初始化失敗", lang))
            )
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            try {
                providerRef?.unbindAll()
            } catch (e: Exception) {
                // already gone
            }
            executor.shutdown()
            wechatExecutor.shutdown()
        }
    }
    LaunchedEffect(torchOn, rig.camera) {
        try {
            rig.camera?.cameraControl?.enableTorch(torchOn)
        } catch (e: Exception) {
            // no flash unit on this camera; ignore
        }
    }
    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
            // The preview is the scan page's core surface; without a
            // label a screen reader lands on it and hears nothing.
            .semantics { contentDescription = tr("相機預覽畫面", lang) }
    )
}

@Composable
private fun ScanOverlay(
    success: Boolean,
    frameSizeDp: Int = 264,
    landscape: Boolean = false
) {
    val lang = LocalAppLanguage.current
    val frameSize = frameSizeDp.dp
    val frameColor by animateColorAsState(
        targetValue = if (success) Color(com.tuxunqr.android.qr.ScanOverlayLogic.SUCCESS_GREEN_ARGB.toInt())
        else Color(
            com.tuxunqr.android.qr.ScanOverlayLogic.frameColorArgb(
                MaterialTheme.colorScheme.primary.toArgb()
                    .toLong() and 0xFFFFFFFFL
            ).toInt()
        ),
        animationSpec = tween(300),
        label = "frameColor"
    )
    val transition = rememberInfiniteTransition(label = "scanline")
    val lineFraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "lineFraction"
    )
    // The frame border gently breathes while waiting for a code
    // (design spec); once a code lands it stays fully opaque.
    val breathFraction by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "frameBreath"
    )
    val checkScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (success) 1f else 0.4f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "checkScale"
    )
    val dim = Color.Black.copy(alpha = 0.45f)
    // One Canvas draws the dim, the frame and the scan line from
    // ONE rounded-rect path (v1.0.102): the mask used to be four
    // rectangles leaving a SQUARE hole behind a ROUNDED border,
    // so the hole's corners poked out past the border's arcs —
    // the nibbled corners in the user's screenshot. The scan
    // line is clipped to the same path, so its ends follow the
    // corners instead of crossing them.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val heightPx = with(density) { maxHeight.toPx() }
        val framePx = with(density) { frameSize.toPx() }
        // Portrait: centred in the window, as always. Landscape:
        // centred in the space left of the side rail, so the
        // frame's right edge never slides under the controls on
        // squarish landscape windows (v1.0.185, LayoutLogic).
        val left = with(density) {
            com.tuxunqr.android.qr.LayoutLogic.frameLeftDp(
                maxWidth.value.toInt(), frameSizeDp, landscape
            ).dp.toPx()
        }
        val centerOffsetDp = com.tuxunqr.android.qr.LayoutLogic
            .frameCenterOffsetDp(
                maxWidth.value.toInt(), frameSizeDp, landscape
            )
        val top = (heightPx - framePx) / 2f
        val cornerPx = with(density) { 24.dp.toPx() }
        val borderColor = frameColor.copy(
            alpha = if (success) 1f else breathFraction
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val holeRect = androidx.compose.ui.geometry.RoundRect(
                left, top, left + framePx, top + framePx,
                androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
            )
            val holePath = Path().apply { addRoundRect(holeRect) }
            val maskPath = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addRoundRect(holeRect)
            }
            drawPath(maskPath, dim)
            if (!success) {
                clipPath(holePath) {
                    val inset = 14.dp.toPx()
                    val y = top + (framePx - 6.dp.toPx()) * lineFraction
                    drawLine(
                        color = frameColor.copy(alpha = 0.85f),
                        start = Offset(left + inset, y),
                        end = Offset(left + framePx - inset, y),
                        strokeWidth = 3.dp.toPx()
                    )
                }
            }
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(framePx, framePx),
                cornerRadius = androidx.compose.ui.geometry
                    .CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 3.dp.toPx())
            )
        }
        if (success) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = tr("掃描成功", lang),
                tint = Color(com.tuxunqr.android.qr.ScanOverlayLogic.SUCCESS_GREEN_ARGB.toInt()),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = centerOffsetDp.dp)
                    .size(72.dp)
                    .scale(checkScale)
            )
        }
        Text(
            if (success) tr("掃描成功", lang) else tr("將 QR 碼或條碼放入框內", lang),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(
                    x = centerOffsetDp.dp,
                    y = with(density) { top.toDp() } + frameSize + 16.dp
                )
        )
    }
}
