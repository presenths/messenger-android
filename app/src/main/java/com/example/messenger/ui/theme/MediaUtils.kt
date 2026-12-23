package com.example.messenger.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File

object MediaUtils {

    fun uriToBase64Image(context: Context, uri: Uri, maxSize: Int = 720, quality: Int = 42): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(input)
            input.close()
            if (original == null) return null
            val scaled = scaleDown(original, maxSize)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    fun uriToAvatarBase64(context: Context, uri: Uri): String? =
        uriToBase64Image(context, uri, maxSize = 220, quality = 38)

    fun base64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxSize: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxSize && height <= maxSize) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val newW: Int
        val newH: Int
        if (ratio > 1) {
            newW = maxSize
            newH = (maxSize / ratio).toInt().coerceAtLeast(1)
        } else {
            newH = maxSize
            newW = (maxSize * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    fun createRecorder(context: Context, file: File): MediaRecorder {
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        recorder.setAudioSamplingRate(16000)
        recorder.setAudioEncodingBitRate(24000)
        recorder.setOutputFile(file.absolutePath)
        recorder.prepare()
        return recorder
    }

    fun fileToBase64(file: File): String? {
        return try {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    fun base64ToFile(context: Context, base64: String, name: String): File? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val file = File(context.cacheDir, name)
            file.writeBytes(bytes)
            file
        } catch (e: Exception) {
            null
        }
    }

    fun playBase64Audio(context: Context, base64: String, onComplete: () -> Unit): MediaPlayer? {
        val file = base64ToFile(context, base64, "voice_${System.currentTimeMillis()}.m4a") ?: return null
        return try {
            val player = MediaPlayer()
            player.setDataSource(file.absolutePath)
            player.prepare()
            player.setOnCompletionListener {
                onComplete()
                it.release()
            }
            player.start()
            player
        } catch (e: Exception) {
            null
        }
    }

    fun extractFirstFrame(context: Context, videoFile: File): Bitmap? {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(0)
            retriever.release()
            frame
        } catch (e: Exception) {
            null
        }
    }
}