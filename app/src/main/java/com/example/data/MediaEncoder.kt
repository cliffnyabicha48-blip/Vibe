package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

data class PickedVideoResult(
    val fileUri: String,
    val thumbnailBase64: String?
)

object MediaEncoder {

    private val bitmapCache = LruCache<String, ImageBitmap>(32)

    private fun cacheKey(base64: String): String = "${base64.length}_${base64.hashCode()}"

    fun getCachedBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return bitmapCache.get(cacheKey(base64))
    }

    suspend fun decodeBase64Async(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        val key = cacheKey(base64)
        bitmapCache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            try {
                val decoded = Base64.decode(base64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)?.asImageBitmap()
                if (bmp != null) {
                    bitmapCache.put(key, bmp)
                }
                bmp
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun encodeUriToBase64(context: Context, uri: Uri, maxDim: Int = 540): String? =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                compressBitmapToBase64(original, maxDim)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun copyPickedVideoAndThumbnail(context: Context, uri: Uri): PickedVideoResult? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "vibe_videos").apply { mkdirs() }
                val targetFile = File(dir, "reel_${System.currentTimeMillis()}.mp4")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null

                if (!targetFile.exists() || targetFile.length() == 0L) return@withContext null

                val thumbBase64 = extractVideoThumbnailBase64(targetFile.absolutePath)
                PickedVideoResult(
                    fileUri = Uri.fromFile(targetFile).toString(),
                    thumbnailBase64 = thumbBase64
                )
            } catch (_: Exception) {
                null
            }
        }

    private fun extractVideoThumbnailBase64(filePath: String): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(filePath)
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) compressBitmapToBase64(frame, 420) else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun compressBitmapToBase64(original: Bitmap, maxDim: Int): String? {
        val scale = max(original.width, original.height).toFloat() / maxDim.toFloat()
        val scaled = if (scale > 1f) {
            val w = (original.width / scale).toInt().coerceAtLeast(1)
            val h = (original.height / scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(original, w, h, true)
        } else {
            original
        }
        var quality = 76
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > 140_000 && quality >= 30)

        if (scaled !== original) {
            scaled.recycle()
        }
        original.recycle()

        if (bytes.size > 170_000) return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    suspend fun saveReelToDevice(
        context: Context,
        title: String,
        videoUrl: String?,
        mediaBase64: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "vibe_clip" }
            val timestamp = System.currentTimeMillis()

            if (!videoUrl.isNullOrBlank()) {
                val fileName = "${safeName}_$timestamp.mp4"
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val values = android.content.ContentValues().apply {
                        put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, fileName)
                        put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(
                            android.provider.MediaStore.Video.Media.RELATIVE_PATH,
                            "${android.os.Environment.DIRECTORY_MOVIES}/Vibe"
                        )
                        put(android.provider.MediaStore.Video.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Could not create video file"))
                    resolver.openOutputStream(uri)?.use { out ->
                        if (videoUrl.startsWith("file://")) {
                            File(Uri.parse(videoUrl).path ?: "").inputStream().use { it.copyTo(out) }
                        } else {
                            java.net.URL(videoUrl).openStream().use { it.copyTo(out) }
                        }
                    }
                    values.clear()
                    values.put(android.provider.MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } else {
                    val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES)
                        ?: context.filesDir
                    val dest = File(dir, fileName)
                    dest.outputStream().use { out ->
                        if (videoUrl.startsWith("file://")) {
                            File(Uri.parse(videoUrl).path ?: "").inputStream().use { it.copyTo(out) }
                        } else {
                            java.net.URL(videoUrl).openStream().use { it.copyTo(out) }
                        }
                    }
                }
                return@withContext Result.success("Saved video to Movies/Vibe")
            }

            val bytes = if (!mediaBase64.isNullOrBlank()) {
                Base64.decode(mediaBase64, Base64.DEFAULT)
            } else {
                val fallback = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
                fallback.eraseColor(android.graphics.Color.parseColor("#141923"))
                val out = ByteArrayOutputStream()
                fallback.compress(Bitmap.CompressFormat.JPEG, 90, out)
                fallback.recycle()
                out.toByteArray()
            }

            val imgName = "${safeName}_$timestamp.jpg"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, imgName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                        "${android.os.Environment.DIRECTORY_PICTURES}/Vibe"
                    )
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create image file"))
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                File(dir, imgName).writeBytes(bytes)
            }
            Result.success("Saved photo to Pictures/Vibe")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m"
            minutes < 1440L -> "${minutes / 60L}h"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        }
    }

    fun formatDuration(seconds: Long): String {
        val mins = seconds / 60L
        val secs = seconds % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
