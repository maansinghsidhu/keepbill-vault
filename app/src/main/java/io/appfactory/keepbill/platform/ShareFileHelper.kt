package io.appfactory.keepbill.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * FileProvider export sharing + OOM-safe bitmap/text decoding from incoming URIs.
 */
object ShareFileHelper {
    private const val MAX_JSON_IMPORT_BYTES = 10 * 1024 * 1024
    private const val EXPORT_MAX_AGE_MS = 24 * 60 * 60 * 1000L

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            // Device lacks a handler for this MIME type; export file remains saved locally.
        }
    }

    suspend fun writeTextExport(
        context: Context,
        filename: String,
        content: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        pruneOldExports(dir)
        val file = File(dir, filename)
        file.writeText(content, Charsets.UTF_8)
        file
    }

    internal fun pruneOldExports(dir: File) {
        val cutoff = System.currentTimeMillis() - EXPORT_MAX_AGE_MS
        dir.listFiles()?.forEach { child ->
            if (child.isFile && child.lastModified() in 1L until cutoff) {
                runCatching { child.delete() }
            }
        }
    }

    suspend fun exportCacheSizeBytes(context: Context): Long = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) return@withContext 0L
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearExportCache(context: Context): Int = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) return@withContext 0
        var removed = 0
        dir.listFiles()?.forEach { child ->
            if (child.isFile && runCatching { child.delete() }.getOrDefault(false)) {
                removed++
            }
        }
        removed
    }

    suspend fun readBoundedTextFromUri(
        context: Context,
        uri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val input =
                context.contentResolver.openInputStream(uri)
                    ?: error("Could not open selected file.")
            input.use { stream ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    require(total <= MAX_JSON_IMPORT_BYTES) {
                        "File exceeds 10 MB backup limit."
                    }
                    out.write(buffer, 0, read)
                }
                val text = out.toString(Charsets.UTF_8.name())
                require(text.isNotBlank()) { "Selected backup file is empty." }
                text
            }
        }
    }

    suspend fun loadBitmapFromUri(
        context: Context,
        uri: Uri,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            if (largest <= 0) return@withContext null

            var sample = 1
            while (largest / sample > 1600) sample *= 2
            val decoded =
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: return@withContext null

            val orientation =
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL,
                        )
                    }
                }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            rotateForExif(decoded, orientation)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: RuntimeException) {
            null
        } catch (_: java.io.IOException) {
            null
        }
    }

    private fun rotateForExif(
        bitmap: Bitmap,
        orientation: Int,
    ): Bitmap {
        val degrees =
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }
}
