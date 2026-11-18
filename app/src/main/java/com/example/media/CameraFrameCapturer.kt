package com.example.media

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Base64
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

class FrameBurstController {
    private val latestFrame = AtomicReference<Bitmap?>(null)

    fun updateLatestFrame(bitmap: Bitmap) {
        val old = latestFrame.getAndSet(bitmap)
        if (old != null && old !== bitmap && !old.isRecycled) {
            old.recycle()
        }
    }

    suspend fun captureFramesBurst(
        frameCount: Int,
        intervalMs: Long = 450L,
        onProgress: (captured: Int, total: Int) -> Unit = { _, _ -> }
    ): List<String> = withContext(Dispatchers.Default) {
        val captured = mutableListOf<String>()
        for (i in 1..frameCount) {
            val bmp = latestFrame.get()
            if (bmp != null && !bmp.isRecycled) {
                encodeBitmapToDataUri(bmp)?.let { captured.add(it) }
            }
            onProgress(i, frameCount)
            if (i < frameCount) {
                delay(intervalMs)
            }
        }
        captured
    }

    private fun encodeBitmapToDataUri(source: Bitmap): String? {
        return try {
            val maxWidth = 480
            val scaled = if (source.width > maxWidth) {
                val ratio = maxWidth.toFloat() / source.width.toFloat()
                val targetHeight = (source.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(source, maxWidth, targetHeight, true)
            } else {
                source
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
            if (scaled !== source) {
                scaled.recycle()
            }
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun FrontCameraPreview(
    controller: FrameBurstController,
    modifier: Modifier = Modifier,
    onCameraError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                analysis.setAnalyzer(executor) { imageProxy ->
                    try {
                        val bmp = imageProxyToRotatedBitmap(imageProxy)
                        if (bmp != null) {
                            controller.updateLatestFrame(bmp)
                        }
                    } catch (_: Throwable) {
                    } finally {
                        imageProxy.close()
                    }
                }

                val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            } catch (t: Throwable) {
                onCameraError(t.message ?: "Camera unavailable on this device.")
            }
        }

        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
            executor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

private fun imageProxyToRotatedBitmap(imageProxy: ImageProxy): Bitmap? {
    val bmp = imageProxy.toBitmap()
    val rotation = imageProxy.imageInfo.rotationDegrees
    if (rotation == 0) return bmp
    val matrix = Matrix().apply {
        postRotate(rotation.toFloat())
        postScale(-1f, 1f) // Mirror front camera naturally
    }
    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
    if (rotated !== bmp) {
        bmp.recycle()
    }
    return rotated
}
