package io.appfactory.keepbill.ui.screens.capture

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.keepbill.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CameraPreviewPane(
    isSerialPlateMode: Boolean,
    onBitmapCaptured: (Bitmap) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPerm = granted
        }
    var cameraUnavailable by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val granted =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                    if (granted && !hasCameraPerm) {
                        cameraUnavailable = false
                    }
                    hasCameraPerm = granted
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!hasCameraPerm || cameraUnavailable) {
        CameraFallbackCard(
            cameraUnavailable = cameraUnavailable,
            onRequestCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            modifier = modifier,
        )
    } else {
        LiveCameraSurface(
            isSerialPlateMode = isSerialPlateMode,
            onBitmapCaptured = onBitmapCaptured,
            onUnavailable = { cameraUnavailable = true },
            onError = onError,
            modifier = modifier,
        )
    }
}

@Composable
private fun CameraFallbackCard(
    cameraUnavailable: Boolean,
    onRequestCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message =
        stringResource(
            if (cameraUnavailable) R.string.camera_unavailable else R.string.camera_permission_prompt,
        )
    Surface(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!cameraUnavailable) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onRequestCamera, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.camera_enable_btn))
                }
            }
        }
    }
}

@Composable
private fun LiveCameraSurface(
    isSerialPlateMode: Boolean,
    onBitmapCaptured: (Bitmap) -> Unit,
    onUnavailable: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var torchEnabled by rememberSaveable { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener =
            Runnable {
                runCatching {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val capture =
                        ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                    provider.unbindAll()
                    val selector = CameraSelector.DEFAULT_BACK_CAMERA
                    val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    camera.cameraControl.enableTorch(torchEnabled)
                    imageCapture = capture
                    boundCamera = camera
                }.onFailure { onUnavailable() }
            }
        future.addListener(listener, executor)
        onDispose {
            if (future.isDone) {
                runCatching { future.get().unbindAll() }
            }
        }
    }

    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color.Black),
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        ViewfinderFrameOverlay(isSerialPlateMode = isSerialPlateMode)
        CameraControlsOverlay(
            torchEnabled = torchEnabled,
            isSerialPlateMode = isSerialPlateMode,
            onToggleTorch = {
                torchEnabled = !torchEnabled
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            },
            onCapture = {
                val cap = imageCapture ?: return@CameraControlsOverlay
                cap.takePicture(
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            scope.launch {
                                val bmp =
                                    withContext(Dispatchers.Default + NonCancellable) {
                                        image.use { proxy -> imageProxyToBitmap(proxy) }
                                    }
                                if (bmp != null) {
                                    onBitmapCaptured(bmp)
                                } else {
                                    onError(context.getString(R.string.camera_decode_error))
                                }
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            onError(exception.localizedMessage ?: context.getString(R.string.camera_capture_failed))
                        }
                    },
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun CameraControlsOverlay(
    torchEnabled: Boolean,
    isSerialPlateMode: Boolean,
    onToggleTorch: () -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleTorch) {
            Icon(
                imageVector = if (torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                contentDescription =
                stringResource(
                    if (torchEnabled) R.string.camera_cd_torch_off else R.string.camera_cd_torch_on,
                ),
                tint = Color.White,
            )
        }
        Button(onClick = onCapture, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CameraAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(if (isSerialPlateMode) R.string.camera_snap_serial else R.string.camera_snap_receipt))
        }
    }
}

@Composable
private fun ViewfinderFrameOverlay(isSerialPlateMode: Boolean) {
    val guideColor = if (isSerialPlateMode) Color(0xFFFBBF24) else Color(0xFF5CC3D8)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val padX = size.width * 0.1f
        val padY = if (isSerialPlateMode) size.height * 0.24f else size.height * 0.12f
        val left = padX
        val right = size.width - padX
        val top = padY
        val bottom = size.height - padY - 24f
        val tick = 22f
        val stroke = 3.5f
        drawLine(guideColor, Offset(left, top), Offset(left + tick, top), stroke)
        drawLine(guideColor, Offset(left, top), Offset(left, top + tick), stroke)
        drawLine(guideColor, Offset(right - tick, top), Offset(right, top), stroke)
        drawLine(guideColor, Offset(right, top), Offset(right, top + tick), stroke)
        drawLine(guideColor, Offset(left, bottom - tick), Offset(left, bottom), stroke)
        drawLine(guideColor, Offset(left, bottom), Offset(left + tick, bottom), stroke)
        drawLine(guideColor, Offset(right - tick, bottom), Offset(right, bottom), stroke)
        drawLine(guideColor, Offset(right, bottom - tick), Offset(right, bottom), stroke)
    }
}

private fun imageProxyToBitmap(proxy: ImageProxy): Bitmap? {
    val buffer = proxy.planes.firstOrNull()?.buffer
    val raw =
        if (buffer != null) {
            val bytes = ByteArray(buffer.remaining()).also { arr -> buffer.get(arr) }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            if (largest > 0) {
                var sample = 1
                while (largest / sample > 1600) sample *= 2
                try {
                    BitmapFactory.decodeByteArray(
                        bytes,
                        0,
                        bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample },
                    )
                } catch (_: OutOfMemoryError) {
                    null
                }
            } else {
                null
            }
        } else {
            null
        }
    val rot = proxy.imageInfo.rotationDegrees
    return if (raw == null || rot == 0) {
        raw
    } else {
        try {
            val matrix = Matrix().apply { postRotate(rot.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it != raw) raw.recycle()
            }
        } catch (_: OutOfMemoryError) {
            raw
        }
    }
}
