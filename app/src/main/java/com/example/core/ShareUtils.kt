package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

private const val TAG = "ShareUtils"

object ShareUtils {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun sharePlainText(context: Context, text: String, chooserTitle: String = "Share") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareHtmlPackage(context: Context, html: String, title: String) {
        try {
            val safeName = title.lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .ifBlank { "rayanexo-site" }
                .take(36)
            val file = File(exportsDir(context), "$safeName.html")
            file.writeText(html, Charsets.UTF_8)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share HTML file", e)
        }
    }

    fun openHtmlInExternalBrowser(context: Context, html: String) {
        try {
            val file = File(exportsDir(context), "rayanexo-preview.html")
            file.writeText(html, Charsets.UTF_8)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open in Browser"))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open HTML in browser", e)
        }
    }

    fun sharePngBitmap(context: Context, bitmap: Bitmap, fileName: String = "rayanexo-image.png") {
        try {
            val file = File(exportsDir(context), fileName)
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, fileName))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share image", e)
        }
    }

    fun shareVideoFile(context: Context, filePath: String, title: String = "Rayanexo Video") {
        try {
            val file = File(filePath)
            if (!file.exists()) return
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share video file", e)
        }
    }

    fun saveVideoToDevice(
        context: Context,
        sourcePath: String,
        fileName: String = "rayanexo-video-${System.currentTimeMillis()}.mp4"
    ): Result<String> {
        val src = File(sourcePath)
        if (!src.exists() || src.length() <= 0L) {
            return Result.failure(IllegalStateException("Video file not found"))
        }
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            return Result.failure(UnsupportedOperationException("USE_SAF"))
        }
        return try {
            val resolver = context.contentResolver
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(
                    android.provider.MediaStore.Video.Media.RELATIVE_PATH,
                    "${android.os.Environment.DIRECTORY_MOVIES}/Rayanexo"
                )
                put(android.provider.MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return Result.failure(IllegalStateException("MediaStore insert failed"))
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                } ?: return Result.failure(IllegalStateException("Unable to open output stream"))
                val doneValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                Result.success(uri.toString())
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                Result.failure(e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save video to MediaStore", e)
            Result.failure(e)
        }
    }

    fun openWebUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open URL: $url", e)
        }
    }
}
