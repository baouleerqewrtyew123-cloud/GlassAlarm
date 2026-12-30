package com.glassalarm.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min

class CameraPermissionState(
    val granted: Boolean,
    val request: () -> Unit,
)

@Composable
fun rememberCameraPermission(): CameraPermissionState {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return CameraPermissionState(granted = granted) { launcher.launch(Manifest.permission.CAMERA) }
}

fun barcodeFormatName(format: Int): String = when (format) {
    Barcode.FORMAT_QR_CODE -> "QR"
    Barcode.FORMAT_CODE_128 -> "CODE_128"
    Barcode.FORMAT_CODE_39 -> "CODE_39"
    Barcode.FORMAT_CODE_93 -> "CODE_93"
    Barcode.FORMAT_CODABAR -> "CODABAR"
    Barcode.FORMAT_DATA_MATRIX -> "DATA_MATRIX"
    Barcode.FORMAT_EAN_13 -> "EAN_13"
    Barcode.FORMAT_EAN_8 -> "EAN_8"
    Barcode.FORMAT_ITF -> "ITF"
    Barcode.FORMAT_UPC_A -> "UPC_A"
    Barcode.FORMAT_UPC_E -> "UPC_E"
    Barcode.FORMAT_PDF417 -> "PDF417"
    Barcode.FORMAT_AZTEC -> "AZTEC"
    else -> "CODE"
}

/**
 * Live CameraX preview with on-device ML Kit barcode scanning (bundled model, works offline).
 * [paused] should be switched to true as soon as a code is accepted to avoid repeated hits.
 */
@Composable
fun BarcodeScannerView(
    modifier: Modifier = Modifier,
    paused: Boolean,
    onScanned: (rawValue: String, formatName: String) -> Unit,
    onError: (String) -> Unit = {},
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val pausedState = rememberUpdatedState(paused)
    val scannedState = rememberUpdatedState(onScanned)
    val errorState = rememberUpdatedState(onError)
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var scanner by remember { mutableStateOf<BarcodeScanner?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val future = ProcessCameraProvider.getInstance(ctx)
            val mainExecutor = ContextCompat.getMainExecutor(ctx)
            future.addListener({
                runCatching {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    val barcodeScanner = BarcodeScanning.getClient()
                    scanner = barcodeScanner
                    var lastAcceptedAt = 0L
                    analysis.setAnalyzer(mainExecutor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (pausedState.value || mediaImage == null) {
                            imageProxy.close()
                        } else {
                            val input = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees,
                            )
                            barcodeScanner.process(input)
                                .addOnSuccessListener { barcodes ->
                                    if (!pausedState.value) {
                                        val code = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }
                                        val now = SystemClock.elapsedRealtime()
                                        if (code != null && now - lastAcceptedAt > 700L) {
                                            lastAcceptedAt = now
                                            scannedState.value(
                                                code.rawValue.orEmpty(),
                                                barcodeFormatName(code.format),
                                            )
                                        }
                                    }
                                }
                                .addOnFailureListener { error ->
                                    errorState.value(error.message ?: "Scanner error")
                                }
                                .addOnCompleteListener { imageProxy.close() }
                        }
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                }.onFailure { error ->
                    errorState.value(error.message ?: "Camera unavailable")
                }
            }, mainExecutor)
            previewView
        },
        onRelease = {
            runCatching { provider?.unbindAll() }
            runCatching { scanner?.close() }
            provider = null
            scanner = null
        },
    )
}

/**
 * CameraX photo capture for the AI item hunt. Increment [captureSignal] to take a photo;
 * [onImage] receives an upright bitmap ready for compression.
 */
@Composable
fun CameraCaptureView(
    modifier: Modifier = Modifier,
    captureSignal: Int,
    onImage: (Bitmap) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageState = rememberUpdatedState(onImage)
    val errorState = rememberUpdatedState(onError)
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var capturing by remember { mutableStateOf(false) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val future = ProcessCameraProvider.getInstance(ctx)
            val mainExecutor = ContextCompat.getMainExecutor(ctx)
            future.addListener({
                runCatching {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCapture = capture
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        capture,
                    )
                }.onFailure { error ->
                    errorState.value(error.message ?: "Camera unavailable")
                }
            }, mainExecutor)
            previewView
        },
        onRelease = {
            runCatching { provider?.unbindAll() }
            provider = null
            imageCapture = null
        },
    )

    LaunchedEffect(captureSignal) {
        if (captureSignal <= 0) return@LaunchedEffect
        var waited = 0
        while (imageCapture == null && waited < 4500) {
            delay(100)
            waited += 100
        }
        val capture = imageCapture
        if (capture == null) {
            errorState.value("Camera is not ready yet")
            return@LaunchedEffect
        }
        if (capturing) return@LaunchedEffect
        capturing = true
        val executor = ContextCompat.getMainExecutor(context)
        capture.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val bitmap = runCatching { imageProxyToBitmap(image) }.getOrNull()
                image.close()
                capturing = false
                if (bitmap != null) {
                    imageState.value(bitmap)
                } else {
                    errorState.value("Could not decode the photo")
                }
            }

            override fun onError(exception: ImageCaptureException) {
                capturing = false
                errorState.value(exception.message ?: "Camera capture failed")
            }
        })
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes[0].buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees
    return if (rotation != 0) {
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } else {
        bitmap
    }
}

fun bitmapToJpegBase64(bitmap: Bitmap, maxDimension: Int = 1024, quality: Int = 80): String {
    val largest = max(bitmap.width, bitmap.height)
    val scale = if (largest > maxDimension) maxDimension.toFloat() / largest else 1f
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val output = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), output)
    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}

@Suppress("unused")
private fun clampDimension(value: Int, maxValue: Int): Int = min(value, maxValue)