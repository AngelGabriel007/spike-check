package com.spikecheck.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

enum class ScanMode(val label: String, val hint: String) {
    BARCODE("Barcode", "Point at a barcode. It scans automatically."),
    LABEL("Label", "Fill the frame with the ingredients or nutrition panel, then tap the shutter."),
    MEAL("Meal", "Photograph your plate from above, then tap the shutter."),
}

@Composable
fun ScanScreen(
    hasAi: Boolean,
    onBarcode: (String) -> Unit,
    onLabel: (ByteArray) -> Unit,
    onMeal: (ByteArray) -> Unit,
    onPickDish: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var mode by rememberSaveable { mutableStateOf(ScanMode.BARCODE) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Scan food", style = MaterialTheme.typography.titleLarge)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            ScanMode.entries.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = mode == m,
                    onClick = { mode = m },
                    shape = SegmentedButtonDefaults.itemShape(i, ScanMode.entries.size),
                ) { Text(m.label) }
            }
        }
        Text(mode.hint, modifier = Modifier.padding(16.dp))
        if (!hasAi && mode != ScanMode.BARCODE) {
            Text(
                "Photo scanning needs an API key in this build. Barcodes and Nigerian dishes still work.",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (granted) {
                CameraView(mode, onBarcode, onLabel, onMeal)
            } else {
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                    Text("Spike Check needs the camera to scan barcodes, labels and meals.")
                    Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.padding(top = 12.dp)) {
                        Text("Allow camera")
                    }
                }
            }
        }
        OutlinedButton(onClick = onPickDish, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Choose a Nigerian dish instead")
        }
    }
}

@Composable
private fun CameraView(
    mode: ScanMode,
    onBarcode: (String) -> Unit,
    onLabel: (ByteArray) -> Unit,
    onMeal: (ByteArray) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentMode by rememberUpdatedState(mode)
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val handled = remember { AtomicBoolean(false) }
    val scanner: BarcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build()
        )
    }
    var busy by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            scanner.close()
            analysisExecutor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { proxy ->
                        if (currentMode != ScanMode.BARCODE || handled.get()) { proxy.close(); return@setAnalyzer }
                        scanBarcode(scanner, proxy) { code ->
                            if (handled.compareAndSet(false, true)) {
                                ContextCompat.getMainExecutor(ctx).execute { currentOnBarcode(code) }
                            }
                        }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, analysis)
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
        )
        if (mode != ScanMode.BARCODE) {
            FilledIconButton(
                onClick = {
                    if (busy) return@FilledIconButton
                    busy = true
                    imageCapture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val jpeg = image.toUploadJpeg()
                                image.close()
                                busy = false
                                if (mode == ScanMode.LABEL) onLabel(jpeg) else onMeal(jpeg)
                            }

                            override fun onError(exception: ImageCaptureException) { busy = false }
                        },
                    )
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp).size(72.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black),
            ) {
                Icon(Icons.Filled.Camera, contentDescription = "Take photo", modifier = Modifier.size(36.dp))
            }
        } else {
            Text(
                "Scanning…",
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
                    .background(Color(0x99000000))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun scanBarcode(scanner: BarcodeScanner, proxy: ImageProxy, onFound: (String) -> Unit) {
    val media = proxy.image ?: run { proxy.close(); return }
    val input = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
    scanner.process(input)
        .addOnSuccessListener { codes -> codes.firstNotNullOfOrNull { it.rawValue }?.let(onFound) }
        .addOnCompleteListener { proxy.close() }
}

/** Upright JPEG, longest side 1280px: plenty for reading a label, small enough to upload quickly. */
private fun ImageProxy.toUploadJpeg(): ByteArray {
    var bitmap = toBitmap()
    val rotation = imageInfo.rotationDegrees
    if (rotation != 0) {
        bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
    }
    val scale = 1280f / maxOf(bitmap.width, bitmap.height)
    if (scale < 1f) {
        bitmap = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
    }
    return ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        out.toByteArray()
    }
}
