package com.tuxunqr.android.ui.screens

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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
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
            { manualTorch(!torchOn) }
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

    fun handleDecoded(decoded: DecodedCode) {
        val now = System.currentTimeMillis()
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
        if (autoCopyOnScan) {
            Actions.copyText(context, decoded.text)
        }
        val content = classifyContent(decoded.text, decoded.format)
        if (autoOpenUrlOnScan && content is ScanContent.Url &&
            Actions.openUrl(context, content.url)
        ) {
            // Habit: open the URL right away and stay on the scan page.
            onRecord(decoded)
            Feedback.scanSuccess(context, vibrateOnScan, soundOnScan)
            successCode = decoded
            scope.launch {
                snackbar.showSnackbar("已自動打開網址，並存進歷史")
                delay(600)
                successCode = null
            }
            return
        }
        successCode = decoded
        Feedback.scanSuccess(context, vibrateOnScan, soundOnScan)
        scope.launch {
            delay(450)
            onSingleResult(decoded)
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
            val results = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    try {
                        val source = ImageDecoder.createSource(context.contentResolver, uri)
                        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = false
                        }
                        QrAndroid.decodeBitmap(bitmap)
                    } catch (e: Exception) {
                        null
                    }
                }
            }
            if (uris.size == 1 && !continuous) {
                val decoded = results.single()
                if (decoded != null) {
                    handleDecoded(decoded)
                } else {
                    snackbar.showSnackbar("這張圖裡沒找到 QR 碼或條碼（鏡像已自動翻正試過）")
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
                snackbar.showSnackbar("這批圖裡沒找到 QR 碼或條碼")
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
                        com.tuxunqr.android.data.HistoryExport.formatCsvRows(rows)
                    } else {
                        com.tuxunqr.android.data.HistoryExport.formatTxtRows(
                            rows, "TuxunQR 連續掃描本批（共 ${rows.size} 條）"
                        )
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
                if (ok) "已導出本批 ${rows.size} 條" else "導出失敗，請再試一次"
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
                enabled = continuous || successCode == null,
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
                onFrameDecoded = { handleDecoded(it) }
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
                frameSizeDp = effectiveFrameDp
            )
            focusMarker?.let { (offset, key) ->
                val ringScale by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = spring(),
                    label = "focusRing"
                )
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
                        .scale(if (key > 0) ringScale else 1f)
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

        // Top bar + continuous toggle over the preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 40.dp, start = 8.dp, end = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (continuous && batch.isNotEmpty() && !continuousAutoSave) {
                        confirmExit = true
                    } else {
                        onBack()
                    }
                }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = Color.White
                    )
                }
                Text(
                    "識別QR",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.weight(1f))
                Text("連續掃描", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.width(6.dp))
                Switch(
                    checked = continuous,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = scanAccent
                    ),
                    onCheckedChange = { on ->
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
                    .width(340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            } else {
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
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
                            "太暗了，開手電筒看得更清",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { manualTorch(true) }) { Text("開啟") }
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
                val summary = remember(latest) {
                    com.tuxunqr.android.data.RecentHistoryLogic.summaryFor(
                        latest,
                        java.text.SimpleDateFormat(
                            "MM-dd HH:mm", java.util.Locale.getDefault()
                        ).format(java.util.Date(latest.timestamp))
                    )
                }
                if (summary != null) {
                    Card(
                        onClick = { onOpenLatest(latest) },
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
                                contentDescription = "打開最近一條"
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
                    Text("1×", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = rig.zoom,
                        onValueChange = { setZoom(it) },
                        valueRange = 1f..rig.maxZoom,
                        colors = SliderDefaults.colors(
                            activeTrackColor = scanAccent,
                            thumbColor = scanAccent
                        ),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            .semantics { contentDescription = "掃描縮放" }
                    )
                    Text(
                        "${(rig.maxZoom * 10).roundToInt() / 10f}×",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            // FlowRow, not Row: at large font sizes the four controls
            // wrap onto two lines instead of squeezing each other out.
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(onClick = openGallery) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("相冊導入")
                }
                if (hasPermission) {
                    if (rig.camera?.cameraInfo?.hasFlashUnit() == true) {
                        FilledTonalButton(onClick = { manualTorch(!torchOn) }) {
                            Icon(
                                if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (torchOn) "關手電筒" else "手電筒")
                        }
                    }
                    FilledTonalButton(onClick = {
                        val nextFront = !useFrontCamera
                        useFrontCamera = nextFront
                        torchOn = false
                        autoTorch.reset()
                        onScanMemoryChange(continuous, nextFront)
                    }) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("切換")
                    }
                }
                FilledTonalButton(onClick = onOpenHistory) {
                    Icon(Icons.Filled.History, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("歷史")
                }
            }
        }
    }

    gallerySummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { gallerySummary = null },
            title = { Text("導入結果") },
            text = {
                Column {
                    Text(
                        buildString {
                            append("共 ${summary.total} 張圖，識別到 ${summary.kept.size} 條")
                            if (summary.duplicates > 0) {
                                append("，重複 ${summary.duplicates} 張已跳過")
                            }
                            if (summary.notFound > 0) {
                                append("，${summary.notFound} 張沒找到碼")
                            }
                            if (galleryGateSkipped > 0) {
                                append(
                                    "，其中 ${galleryGateSkipped} 條這批已掃過、" +
                                        "按「同一條碼只記一次」跳過"
                                )
                            }
                            if (summary.kept.isEmpty()) {
                                append("。換幾張清楚一點的圖再試試。")
                            } else {
                                append("。點任意一條查看結果。")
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
                                            .displayName(item.format),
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
                Button(onClick = { gallerySummary = null }) { Text("完成") }
            }
        )
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("結束連續掃描？") },
            text = { Text("這一批量了 ${batch.size} 件，還沒存進歷史。") },
            confirmButton = {
                Button(onClick = {
                    confirmExit = false
                    finishBatch()
                }) { Text("保存並結束") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        confirmExit = false
                        batch = emptyList()
                        dedupGate.reset()
                        dedupSkipped = 0
                        onBack()
                    }) { Text("放棄這批") }
                    TextButton(onClick = { confirmExit = false }) { Text("繼續掃") }
                }
            }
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
    dedupSkipped: Int = 0
) {
    var showExportDialog by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("本批已掃", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Badge { Text("${batch.size}") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onToggleExpand, enabled = batch.isNotEmpty()) {
                    Text(if (expanded) "收起" else "展開")
                }
                Button(onClick = onFinish, shape = MaterialTheme.shapes.extraLarge) {
                    Text("完成")
                }
            }
            // Per-format counts (real data, recomputed as items come
            // and go) plus this batch's export entry. An empty batch
            // shows no stats line and a disabled export button.
            Row(verticalAlignment = Alignment.CenterVertically) {
                val statsText = remember(batch) {
                    com.tuxunqr.android.qr.BatchStatsLogic.summaryText(
                        batch.map { it.format }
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
                    onClick = { showExportDialog = true },
                    enabled = batch.isNotEmpty()
                ) {
                    Text("導出本批")
                }
            }
            // Dedupe-once hint (v1.0.75): a quiet line, only
            // while the habit is on and something was actually
            // skipped — no snackbar, scanning is never blocked.
            if (dedupeOnce && dedupSkipped > 0) {
                Text(
                    "同一條碼只記一次，已跳過重複 $dedupSkipped 次",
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
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                                    com.tuxunqr.android.qr.FormatNames.displayName(item.format),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteItem(item) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "刪除這一條")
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
            title = { Text("導出本批") },
            text = { Text("把這一批量到的 ${batch.size} 條存成文件，格式、內容、時間都帶上。") },
            confirmButton = {
                TextButton(onClick = {
                    showExportDialog = false
                    onExport("txt")
                }) { Text("TXT") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showExportDialog = false
                        onExport("csv")
                    }) { Text("CSV") }
                    TextButton(onClick = { showExportDialog = false }) { Text("取消") }
                }
            }
        )
    }
}

@Composable
private fun CameraFailedCard(
    reason: String,
    onRetry: () -> Unit,
    onGallery: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("相機打不開", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "相機沒能啟動（$reason）。可以再試一次，或者先從相冊導入圖片識別。",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text("重試") }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onGallery,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) { Text("從相冊導入") }
            }
        }
    }
}

@Composable
private fun NoPermissionContent(
    requestedOnce: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onGallery: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val permanentlyDenied = requestedOnce && activity != null &&
        !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("需要相機權限", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "掃描要用相機對著 QR 碼。畫面只在本機識別，不上傳、不保存，放心授權。\n" +
                        "不想給相機權限也沒關係，可以從相冊導入圖片識別。",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                if (permanentlyDenied) {
                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text("去系統設置開啟")
                    }
                } else {
                    Button(
                        onClick = onRequest,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.extraLarge
                    ) {
                        Text("授予相機權限")
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onGallery,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Text("從相冊導入")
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
    onFrameDecoded: (DecodedCode) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    rig.previewView = previewView
    val executor = remember { Executors.newSingleThreadExecutor() }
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
                            val rawHit = QrAndroid.decodeImageProxy(
                                imageProxy,
                                invertRef.value,
                                frameIndex,
                                reportLuminance
                            )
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
                            confirmTracker.onFrame(rawHit)?.let { confirmed ->
                                decodedRef.value(confirmed)
                            }
                        }
                    } else {
                        // Scanning is paused (e.g. a single-mode
                        // result is being shown): a half-counted
                        // candidate must not survive the pause.
                        confirmTracker.reset()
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
                CameraBindState.Failed(e.message ?: "相機初始化失敗")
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
            .semantics { contentDescription = "相機預覽畫面" }
    )
}

@Composable
private fun ScanOverlay(success: Boolean, frameSizeDp: Int = 264) {
    val frameSize = frameSizeDp.dp
    val frameColor by animateColorAsState(
        targetValue = if (success) Color(0xFF4CAF50)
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
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f).background(dim))
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).height(frameSize).background(dim))
            Box(
                modifier = Modifier
                    .size(frameSize)
                    .border(
                        3.dp,
                        frameColor.copy(alpha = if (success) 1f else breathFraction),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                if (!success) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .offset(y = (frameSize - 6.dp) * lineFraction)
                            .padding(horizontal = 14.dp)
                            .background(frameColor.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                    )
                } else {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "掃描成功",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .scale(checkScale)
                    )
                }
            }
            Box(modifier = Modifier.weight(1f).height(frameSize).background(dim))
        }
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).background(dim),
            contentAlignment = Alignment.TopCenter
        ) {
            Text(
                if (success) "掃描成功" else "將 QR 碼或條碼放入框內",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}
