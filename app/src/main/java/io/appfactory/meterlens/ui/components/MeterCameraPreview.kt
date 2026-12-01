package io.appfactory.meterlens.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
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
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.runBlocking
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private class FrameThrottleConfig(
    val isFrozenProvider: () -> Boolean,
    val onFrameBitmap: suspend (Bitmap) -> Unit,
    val isProcessing: AtomicBoolean,
    val lastProcessedMs: AtomicLong,
    val isDisposed: AtomicBoolean,
)

/**
 * Reusable CameraX viewfinder with torch toggle & throttled frame delivery for Meter OCR.
 * Calls [onCameraUnavailable] gracefully if hardware camera is absent (e.g., Robolectric/AVD).
 */
@Composable
fun MeterCameraPreview(
    torchEnabled: Boolean,
    isFrozen: Boolean,
    onFrameBitmap: suspend (Bitmap) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestFrozen by rememberUpdatedState(isFrozen)
    val latestOnFrame by rememberUpdatedState(onFrameBitmap)
    val latestOnUnavailable by rememberUpdatedState(onCameraUnavailable)

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val isProcessing = remember { AtomicBoolean(false) }
    val lastProcessedMs = remember { AtomicLong(0L) }

    val previewView =
        remember {
            PreviewView(context).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

    LaunchedEffect(boundCamera, torchEnabled) {
        runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    DisposableEffect(lifecycleOwner) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val isDisposed = AtomicBoolean(false)
        val config =
            FrameThrottleConfig(
                isFrozenProvider = { latestFrozen },
                onFrameBitmap = latestOnFrame,
                isProcessing = isProcessing,
                lastProcessedMs = lastProcessedMs,
                isDisposed = isDisposed,
            )
        var providerRef: ProcessCameraProvider? = null
        bindMeterCameraLifecycle(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            executor = analysisExecutor,
            config = config,
            onProviderReady = { providerRef = it },
            onCameraBound = { boundCamera = it },
            onCameraUnavailable = latestOnUnavailable,
        )
        onDispose {
            isDisposed.set(true)
            runCatching { providerRef?.unbindAll() }
            boundCamera = null
            analysisExecutor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Suppress("LongParameterList")
private fun bindMeterCameraLifecycle(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    executor: ExecutorService,
    config: FrameThrottleConfig,
    onProviderReady: (ProcessCameraProvider) -> Unit,
    onCameraBound: (Camera) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    val providerFuture = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
    if (providerFuture == null) {
        onCameraUnavailable()
        return
    }
    providerFuture.addListener(
        {
            try {
                if (config.isDisposed.get()) return@addListener
                val provider = providerFuture.get()
                if (config.isDisposed.get()) return@addListener
                onProviderReady(provider)
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val analysis = buildMeterImageAnalysis(executor, config)
                provider.unbindAll()
                onCameraBound(
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    ),
                )
            } catch (_: ExecutionException) {
                onCameraUnavailable()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                onCameraUnavailable()
            } catch (_: IllegalStateException) {
                onCameraUnavailable()
            } catch (_: IllegalArgumentException) {
                onCameraUnavailable()
            } catch (_: RuntimeException) {
                onCameraUnavailable()
            }
        },
        ContextCompat.getMainExecutor(context),
    )
}

private fun buildMeterImageAnalysis(executor: ExecutorService, config: FrameThrottleConfig): ImageAnalysis =
    ImageAnalysis
        .Builder()
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()
        .apply {
            setAnalyzer(executor) { imageProxy ->
                try {
                    if (shouldCaptureFrame(config)) {
                        val bmp = runCatching { imageProxy.toBitmap() }.getOrNull()
                        if (bmp != null && !config.isDisposed.get()) {
                            runBlocking { config.onFrameBitmap(bmp) }
                        }
                    }
                } finally {
                    config.isProcessing.set(false)
                    imageProxy.close()
                }
            }
        }

private fun shouldCaptureFrame(config: FrameThrottleConfig): Boolean {
    val active = !config.isDisposed.get() && !config.isFrozenProvider()
    val elapsed = System.currentTimeMillis() - config.lastProcessedMs.get() >= 550L
    val ready = active && elapsed && config.isProcessing.compareAndSet(false, true)
    if (ready) {
        config.lastProcessedMs.set(System.currentTimeMillis())
    }
    return ready
}
