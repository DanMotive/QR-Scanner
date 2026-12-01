package com.danmotive.qrscanner.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RectF
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.danmotive.qrscanner.R
import com.danmotive.qrscanner.ui.components.ResultCard
import com.danmotive.qrscanner.ui.core.isOpenableLink
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.min

private const val RETICLE_WIDTH_FRACTION = 0.68f

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun uprightCropRect(image: ImageProxy): RectF {
    val crop = image.cropRect
    val width = image.width.toFloat()
    val height = image.height.toFloat()
    return when (image.imageInfo.rotationDegrees) {
        90 -> RectF(height - crop.bottom, crop.left.toFloat(), height - crop.top, crop.right.toFloat())
        180 -> RectF(width - crop.right, height - crop.bottom, width - crop.left, height - crop.top)
        270 -> RectF(crop.top.toFloat(), width - crop.right, crop.bottom.toFloat(), width - crop.left)
        else -> RectF(crop)
    }
}

@Composable
fun ScanScreen(
    onHistoryClick: () -> Unit,
    onScanned: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val openErrorMessage = stringResource(R.string.error_link)
    val copiedMessage = stringResource(R.string.copied)
    val qrNotFoundMessage = stringResource(R.string.qr_not_found)
    val scanErrorMessage = stringResource(R.string.scan_error)
    val imageOpenErrorMessage = stringResource(R.string.image_open_error)
    val resetZoomLabel = stringResource(R.string.zoom_reset)
    val historyTitle = stringResource(R.string.history_title)
    val shareTitle = stringResource(R.string.share_via)
    val haptic = LocalHapticFeedback.current

    var hasPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var permissionDeniedPermanently by rememberSaveable { mutableStateOf(false) }

    var result by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    val hasFlash = remember(camera) { camera?.cameraInfo?.hasFlashUnit() == true }
    val scanned = remember { AtomicBoolean(result != null) }
    var torchOn by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    val screenActive = remember { AtomicBoolean(true) }
    val photoInFlight = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        screenActive.set(true)
        onDispose { screenActive.set(false) }
    }

    fun applyZoom(target: Float) {
        val control = camera?.cameraControl ?: return
        val zoomState = camera?.cameraInfo?.zoomState?.value ?: return
        val clamped = target.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        zoomRatio = clamped
        control.setZoomRatio(clamped)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        permissionRequested = true
        if (granted) {
            permissionDeniedPermanently = false
        } else {
            val showRationale = context.findActivity()?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.CAMERA
                )
            } ?: true
            permissionDeniedPermanently = !showRationale
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->

        if (uri != null && screenActive.get()) {
            photoInFlight.set(true)
            result = null
            error = null
            scanned.set(true)

            scope.launch {
                var photoScanner: BarcodeScanner? = null

                try {
                    val image = withContext(Dispatchers.IO) {
                        InputImage.fromFilePath(context, uri)
                    }
                    val client = withContext(Dispatchers.IO) {
                        BarcodeScanning.getClient(
                            BarcodeScannerOptions.Builder()
                                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                                .build()
                        )
                    }
                    photoScanner = client
                    client.process(image)
                        .addOnSuccessListener { barcodes ->
                            if (!screenActive.get()) return@addOnSuccessListener
                            val value = barcodes.firstNotNullOfOrNull {
                                it.rawValue ?: it.displayValue
                            }
                            if (value != null) {
                                result = value
                                onScanned(value)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                Toast.makeText(context, qrNotFoundMessage, Toast.LENGTH_SHORT)
                                    .show()
                            }
                        }
                        .addOnFailureListener {
                            if (screenActive.get()) {
                                Toast.makeText(context, scanErrorMessage, Toast.LENGTH_SHORT).show()
                            }
                        }
                        .addOnCompleteListener {
                            client.close()
                            photoInFlight.set(false)
                            if (screenActive.get()) scanned.set(result != null)
                        }
                } catch (_: Exception) {
                    photoScanner?.close()
                    photoInFlight.set(false)
                    scanned.set(result != null)
                    if (screenActive.get()) {
                        Toast.makeText(context, imageOpenErrorMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                hasPermission = granted
                if (granted) {
                    permissionDeniedPermanently = false
                } else if (permissionRequested) {
                    val showRationale = context.findActivity()?.let {
                        ActivityCompat.shouldShowRequestPermissionRationale(
                            it,
                            Manifest.permission.CAMERA
                        )
                    } ?: true
                    permissionDeniedPermanently = !showRationale
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(result) {
        scanned.set(result != null || photoInFlight.get())
        if (result != null) {
            if (camera?.cameraInfo?.hasFlashUnit() == true) {
                camera?.cameraControl?.enableTorch(false)
            }
            torchOn = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { previewSize = it }
    ) {

        if (hasPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).also {
                        it.scaleType = PreviewView.ScaleType.FILL_CENTER
                        it.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        previewView = it
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
            )

            DisposableEffect(previewView, lifecycleOwner, previewSize) {
                val view = previewView
                val disposed = AtomicBoolean(false)
                val executor = Executors.newSingleThreadExecutor()
                val directExecutor = Executor { it.run() }
                val scannerLock = Any()
                var scanner: BarcodeScanner? = null
                var processing = false
                var cameraProvider: ProcessCameraProvider? = null
                var boundPreview: Preview? = null
                var boundAnalysis: ImageAnalysis? = null

                fun finishFrame(imageProxy: ImageProxy) {
                    synchronized(scannerLock) {
                        try {
                            imageProxy.close()
                        } finally {
                            processing = false
                            if (disposed.get()) {
                                scanner?.close()
                                scanner = null
                            }
                        }
                    }
                }

                val bindCamera = Runnable {
                    if (view != null && !disposed.get()) {
                        val future = ProcessCameraProvider.getInstance(context)
                        future.addListener({
                            if (disposed.get()) return@addListener
                            try {
                                val provider = future.get()
                                val viewPort = view.viewPort ?: return@addListener
                                val rotation = view.display?.rotation ?: return@addListener
                                cameraProvider = provider
                                val preview = Preview.Builder()
                                    .setTargetRotation(rotation)
                                    .build().also { it.surfaceProvider = view.surfaceProvider }
                                val analysis = ImageAnalysis.Builder()
                                    .setTargetRotation(rotation)
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                boundPreview = preview
                                boundAnalysis = analysis

                                analysis.setAnalyzer(executor, object : ImageAnalysis.Analyzer {
                                    @androidx.annotation.OptIn(ExperimentalGetImage::class)
                                    override fun analyze(imageProxy: ImageProxy) {
                                        synchronized(scannerLock) {
                                            if (disposed.get() || scanned.get() || photoInFlight.get()) {
                                                imageProxy.close()
                                                return
                                            }
                                            val mediaImage = imageProxy.image
                                            if (mediaImage == null) {
                                                imageProxy.close()
                                                return
                                            }
                                            processing = true
                                            try {
                                                val image = InputImage.fromMediaImage(
                                                    mediaImage, imageProxy.imageInfo.rotationDegrees
                                                )
                                                val crop = uprightCropRect(imageProxy)
                                                val client = scanner ?: BarcodeScanning.getClient(
                                                    BarcodeScannerOptions.Builder()
                                                        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                                                        .build()
                                                ).also { scanner = it }
                                                client.process(image)
                                                    .addOnSuccessListener { barcodes ->
                                                        if (disposed.get() || !screenActive.get() ||
                                                            photoInFlight.get() ||
                                                            !lifecycleOwner.lifecycle.currentState
                                                                .isAtLeast(Lifecycle.State.RESUMED)
                                                        ) return@addOnSuccessListener

                                                        val width = previewSize.width.toFloat()
                                                        val height = previewSize.height.toFloat()
                                                        if (width <= 0f || height <= 0f) {
                                                            return@addOnSuccessListener
                                                        }
                                                        val visibleWidth = min(
                                                            crop.width(), crop.height() * width / height
                                                        )
                                                        val visibleHeight = min(
                                                            crop.height(), crop.width() * height / width
                                                        )
                                                        val halfSide = min(visibleWidth, visibleHeight) *
                                                            RETICLE_WIDTH_FRACTION / 2f
                                                        val value = barcodes.asSequence()
                                                            .filter { it.rawValue != null }
                                                            .mapNotNull { barcode ->
                                                                val box = barcode.boundingBox
                                                                    ?: return@mapNotNull null
                                                                val dx = box.exactCenterX() - crop.centerX()
                                                                val dy = box.exactCenterY() - crop.centerY()
                                                                if (abs(dx) <= halfSide && abs(dy) <= halfSide) {
                                                                    dx * dx + dy * dy to barcode.rawValue
                                                                } else null
                                                            }
                                                            .minByOrNull { it.first }?.second
                                                        if (value != null && scanned.compareAndSet(false, true)) {
                                                            result = value
                                                            onScanned(value)
                                                            haptic.performHapticFeedback(
                                                                HapticFeedbackType.LongPress
                                                            )
                                                        }
                                                    }
                                                    .addOnCompleteListener(directExecutor) {
                                                        finishFrame(imageProxy)
                                                    }
                                            } catch (_: Exception) {
                                                finishFrame(imageProxy)
                                            }
                                        }
                                    }
                                })

                                val group = UseCaseGroup.Builder()
                                    .addUseCase(preview)
                                    .addUseCase(analysis)
                                    .setViewPort(viewPort)
                                    .build()
                                camera = provider.bindToLifecycle(
                                    lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, group
                                )
                                error = null
                                camera?.cameraInfo?.zoomState?.value?.let { zoomRatio = it.zoomRatio }
                            } catch (e: Exception) {
                                if (!disposed.get()) error = e.message
                            }
                        }, ContextCompat.getMainExecutor(context))
                    }
                }
                if (view != null && previewSize.width > 0 && previewSize.height > 0) {
                    view.post(bindCamera)
                }

                onDispose {
                    disposed.set(true)
                    view?.removeCallbacks(bindCamera)
                    boundAnalysis?.clearAnalyzer()
                    val preview = boundPreview
                    val analysis = boundAnalysis
                    if (preview != null && analysis != null) {
                        cameraProvider?.unbind(preview, analysis)
                    }
                    camera = null
                    torchOn = false
                    zoomRatio = 1f
                    synchronized(scannerLock) {
                        if (!processing) {
                            scanner?.close()
                            scanner = null
                        }
                    }
                    executor.shutdown()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(
                        if (permissionDeniedPermanently) {
                            R.string.camera_permission_blocked
                        } else {
                            R.string.camera_permission_needed
                        }
                    )
                )
                Button(
                    onClick = {
                        if (permissionDeniedPermanently) {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        } else {
                            launcher.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    // Кнопка, если нет разрешения к камере
                    Icon(
                        imageVector = if (permissionDeniedPermanently) {
                            Icons.Filled.Build
                        } else {
                            Icons.Filled.CameraAlt
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        stringResource(
                            if (permissionDeniedPermanently) {
                                R.string.open_settings
                            } else {
                                R.string.allow_camera
                            }
                        )
                    )
                }
            }
        }

        error?.let {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(stringResource(R.string.camera_error, it))
            }
        }

        result?.let { value ->
            ResultCard(
                value = value,
                // Кнопка открытия ссылки
                onOpenLink = {
                    try {
                        if (!isOpenableLink(value)) throw IllegalArgumentException()
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, value.trim().toUri().normalizeScheme())
                                .addCategory(Intent.CATEGORY_BROWSABLE)
                        )
                    } catch (_: RuntimeException) {
                        Toast.makeText(
                            context,
                            openErrorMessage,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                // Кнопка копирования
                onCopy = {
                    clipboard.setText(AnnotatedString(value))
                    Toast.makeText(
                        context,
                        copiedMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                },
                // Кнопка скана снова
                onScanAgain = {
                    result = null
                    scanned.set(false)
                },
                onShare = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, value)
                    }
                    context.startActivity(Intent.createChooser(intent, shareTitle))
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }

        // Жест зума
        if (result == null && hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(camera) {
                        detectTransformGestures { _, _, zoom, _ ->
                            applyZoom(zoomRatio * zoom)
                        }
                    }
            )
        }

        // Прицел и подсказка в центре
        if (result == null && hasPermission) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val reticleSize = minOf(maxWidth, maxHeight) * RETICLE_WIDTH_FRACTION

                ScanReticle(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(reticleSize)
                )

                Text(
                    text = stringResource(R.string.point_camera_hint),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = reticleSize / 2 + 20.dp)
                )
            }
        }

        // Кнопка импорта фотографии
        if (result == null) {
            Button(
                onClick = {
                    photoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.67f),
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = null
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.scan_from_photo))
            }
        }

        // Кнопка вспышки
        if (hasFlash) {
            IconButton(
                onClick = {
                    val c = camera
                    if (c != null) {
                        torchOn = !torchOn
                        c.cameraControl.enableTorch(torchOn)
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_flash),
                    contentDescription = stringResource(R.string.flash),
                    tint = if (torchOn) Color(0xFFFFC107) else Color.White
                )
            }
        }
        // Индикатор зума
        if (hasPermission && result == null && zoomRatio > 1.01f) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 72.dp)
                    .semantics { contentDescription = resetZoomLabel }
                    .clickable { applyZoom(1f) }
            ) {
                Text(
                    text = "%.1f×".format(zoomRatio),
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    )
                )
            }
        }
// Кнопка истории
        IconButton(
            onClick = onHistoryClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 16.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = historyTitle,
                tint = Color.White
            )
        }
    }
}

// Прицел сканера
@Composable
private fun ScanReticle(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 3.dp.toPx()
        val edgeInset = strokeWidth / 2f
        val arm = 32.dp.toPx()
        val radius = 14.dp.toPx()

        val left = edgeInset
        val top = edgeInset
        val right = size.width - edgeInset
        val bottom = size.height - edgeInset

        fun cornerPath(x: Float, y: Float, dx: Float, dy: Float): Path =
            Path().apply {
                moveTo(x, y + dy * arm)
                lineTo(x, y + dy * radius)
                quadraticTo(x, y, x + dx * radius, y)
                lineTo(x + dx * arm, y)
            }

        val paths = listOf(
            cornerPath(left, top, 1f, 1f),
            cornerPath(right, top, -1f, 1f),
            cornerPath(left, bottom, 1f, -1f),
            cornerPath(right, bottom, -1f, -1f)
        )

        paths.forEach { path ->
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}
