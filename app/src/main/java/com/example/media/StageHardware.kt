package com.example.media

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

private const val MEDIA_TAG = "StageHardware"

/**
 * Real CameraX live preview surface for the current user's stage tile.
 * Automatically binds to the Compose lifecycle and releases on dispose.
 */
@Composable
fun LocalCameraPreview(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener(
            {
                try {
                    val provider = cameraProviderFuture.get()
                    boundProvider = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val primarySelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    val selector = when {
                        provider.hasCamera(primarySelector) -> primarySelector
                        provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                        provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> null
                    }
                    provider.unbindAll()
                    if (selector != null) {
                        provider.bindToLifecycle(lifecycleOwner, selector, preview)
                    }
                } catch (e: Exception) {
                    Log.w(MEDIA_TAG, "Unable to bind CameraX preview: ${e.message}")
                }
            },
            executor
        )

        onDispose {
            runCatching { boundProvider?.unbindAll() }
        }
    }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Captures real microphone RMS amplitude via Android AudioRecord when micActive is true
 * and RECORD_AUDIO permission is granted. Returns normalized amplitude in 0f..1f.
 */
@Composable
fun rememberLiveMicAmplitude(micActive: Boolean): State<Float> {
    val context = LocalContext.current
    val amplitude = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(micActive) {
        if (!micActive) {
            amplitude.floatValue = 0f
            return@LaunchedEffect
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            amplitude.floatValue = 0f
            return@LaunchedEffect
        }

        withContext(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) {
                amplitude.floatValue = 0f
                return@withContext
            }

            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuffer * 2
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    amplitude.floatValue = 0f
                    return@withContext
                }
                recorder.startRecording()
                val buffer = ShortArray(minBuffer / 2)
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) {
                            val v = buffer[i].toDouble()
                            sum += v * v
                        }
                        val rms = sqrt(sum / read)
                        val normalized = (rms / 4500.0).toFloat().coerceIn(0f, 1f)
                        amplitude.floatValue = normalized
                    }
                    delay(75L)
                }
            } catch (e: SecurityException) {
                Log.w(MEDIA_TAG, "Mic permission missing during AudioRecord: ${e.message}")
            } catch (e: Exception) {
                Log.w(MEDIA_TAG, "AudioRecord unavailable: ${e.message}")
            } finally {
                amplitude.floatValue = 0f
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
            }
        }
    }

    return amplitude
}
