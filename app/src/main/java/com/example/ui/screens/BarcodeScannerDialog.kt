package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.food.BarcodeDecoder
import com.example.ui.components.PawEyebrow
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-demand offline CameraX + ZXing barcode scanner dialog for pet food EAN-13 / EAN-8 / UPC codes.
 * Requests CAMERA permission strictly when opened and degrades gracefully if denied or unavailable.
 */
@Composable
internal fun BarcodeScannerDialog(
    onDismiss: () -> Unit,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val cameraInitErrorMsg = stringResource(R.string.barcode_camera_init_error)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequested = true
    }

    val hasCameraHardware = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    LaunchedEffect(hasCameraHardware) {
        if (hasCameraHardware && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("barcode_scanner_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PawEyebrow(text = stringResource(R.string.barcode_scanner_eyebrow))
                        Text(
                            text = stringResource(R.string.barcode_scanner_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("barcode_scanner_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                }

                when {
                    !hasCameraHardware -> {
                        Text(
                            text = stringResource(R.string.barcode_no_camera_hardware),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.barcode_manual_fallback))
                        }
                    }
                    !hasCameraPermission -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (permissionRequested) R.string.barcode_permission_denied
                                    else R.string.barcode_permission_rationale
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("barcode_request_permission_button")
                                ) {
                                    Text(stringResource(R.string.barcode_allow_camera))
                                }
                            }
                        }
                    }
                    cameraError != null -> {
                        Text(
                            text = cameraError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.barcode_manual_fallback))
                        }
                    }
                    else -> {
                        val delivered = remember { AtomicBoolean(false) }
                        val mainHandler = remember { Handler(Looper.getMainLooper()) }
                        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                        val previewView = remember {
                            PreviewView(context).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                            }
                        }

                        DisposableEffect(lifecycleOwner) {
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                            var boundProvider: ProcessCameraProvider? = null
                            var isDisposed = false
                            cameraProviderFuture.addListener({
                                if (isDisposed || analysisExecutor.isShutdown) return@addListener
                                try {
                                    val provider = cameraProviderFuture.get()
                                    if (isDisposed || analysisExecutor.isShutdown) return@addListener
                                    boundProvider = provider
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            if (isDisposed || delivered.get()) return@setAnalyzer
                                            val plane = imageProxy.planes.firstOrNull() ?: return@setAnalyzer
                                            val buffer = plane.buffer
                                            val bytes = ByteArray(buffer.remaining())
                                            buffer.get(bytes)
                                            val code = BarcodeDecoder.decodeYPlane(
                                                yBytes = bytes,
                                                width = imageProxy.width,
                                                height = imageProxy.height,
                                                rowStride = plane.rowStride,
                                                pixelStride = plane.pixelStride,
                                                rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                            )
                                            if (code != null && !isDisposed && delivered.compareAndSet(false, true)) {
                                                mainHandler.post {
                                                    if (!isDisposed) onBarcodeDetected(code)
                                                }
                                            }
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                } catch (e: Exception) {
                                    if (!isDisposed) {
                                        cameraError = cameraInitErrorMsg
                                    }
                                }
                            }, ContextCompat.getMainExecutor(context))

                            onDispose {
                                isDisposed = true
                                runCatching { boundProvider?.unbindAll() }
                                analysisExecutor.shutdown()
                                mainHandler.removeCallbacksAndMessages(null)
                            }
                        }

                        val frameColor = MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { previewView },
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxW = size.width * 0.78f
                                val boxH = size.height * 0.44f
                                val left = (size.width - boxW) / 2f
                                val top = (size.height - boxH) / 2f
                                drawRoundRect(
                                    color = frameColor,
                                    topLeft = Offset(left, top),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                drawLine(
                                    color = frameColor.copy(alpha = 0.85f),
                                    start = Offset(left + 12.dp.toPx(), size.height / 2f),
                                    end = Offset(left + boxW - 12.dp.toPx(), size.height / 2f),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.barcode_scanner_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.barcode_manual_fallback))
                        }
                    }
                }
            }
        }
    }
}
