package com.example.messenger.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.messenger.ui.theme.AppColors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun VideoCircleScreen(
    onRecorded: (File, Long) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isRecording by remember { mutableStateOf(false) }
    var recordStart by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    LaunchedEffect(Unit) {
        if (!hasCamera || !hasMic) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                durationMs = System.currentTimeMillis() - recordStart
                if (durationMs >= 5000L) {
                    activeRecording?.stop()
                    activeRecording = null
                    isRecording = false
                    val file = outputFile
                    if (file != null && file.exists()) onRecorded(file, durationMs.coerceAtMost(5000L))
                    break
                }
                delay(100)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRecording?.stop()
            activeRecording = null
        }
    }

    fun startRecording() {
        if (!hasCamera || !hasMic) return
        val file = File(context.cacheDir, "circle_${System.currentTimeMillis()}.mp4")
        outputFile = file
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.SD))
            .build()
        val videoCapture = VideoCapture.withOutput(recorder)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build()
            val selector = CameraSelector.DEFAULT_FRONT_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                val pending = videoCapture.output
                    .prepareRecording(context, FileOutputOptions.Builder(file).build())
                    .withAudioEnabled()
                    .start(ContextCompat.getMainExecutor(context)) { event ->
                        if (event is VideoRecordEvent.Status) {
                            durationMs = event.recordingStats.recordedDurationNanos / 1_000_000
                        }
                    }
                activeRecording = pending
                recordStart = System.currentTimeMillis()
                isRecording = true
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
        isRecording = false
        val file = outputFile
        val dur = System.currentTimeMillis() - recordStart
        if (file != null && file.exists() && dur > 300) {
            onRecorded(file, dur.coerceAtMost(5000L))
        } else {
            onCancel()
        }
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(320.dp).clip(CircleShape).background(Color.DarkGray),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                        val selector = CameraSelector.DEFAULT_FRONT_CAMERA
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                        } catch (_: Exception) { }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isRecording) {
            Text(
                text = "00:${(durationMs / 1000).toString().padStart(2, '0')} / 00:05",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 32.dp)
            )
        }

        IconButton(
            onClick = {
                activeRecording?.stop()
                activeRecording = null
                onCancel()
            },
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Icon(Icons.Default.Close, "Отмена", tint = Color.White)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
                .size(72.dp)
                .clip(CircleShape)
                .background(if (isRecording) Color.Red else AppColors.Accent)
                .clickable { if (isRecording) stopRecording() else startRecording() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                contentDescription = if (isRecording) "Стоп" else "Запись",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}