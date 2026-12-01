package io.appfactory.keepbill.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import io.appfactory.keepbill.domain.demo.DemoDocumentSample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

/**
 * Thermal-ink adaptive high-contrast enhancer & proof-image persistence helper.
 * Normalizes uneven desk illumination on faded thermal paper so text remains crisp forever.
 */
object ThermalInkEnhancer {
    private const val MAX_PREVIEW_DIM = 1440
    private const val GRID_CELLS = 12
    private val fileSeq = AtomicInteger(0)

    suspend fun enhanceThermalBitmap(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        if (source.width <= 0 || source.height <= 0) {
            return@withContext Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
        val softwareSource =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
                source.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                source
            }
        val scaled = scaleDownIfNeeded(softwareSource, MAX_PREVIEW_DIM)
        try {
            val width = scaled.width.coerceAtLeast(1)
            val height = scaled.height.coerceAtLeast(1)
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)

            val luma = FloatArray(pixels.size)
            for (i in pixels.indices) {
                val px = pixels[i]
                luma[i] = 0.299f * Color.red(px) + 0.587f * Color.green(px) + 0.114f * Color.blue(px)
            }

            val bgGrid = estimateLocalPaperWhite(luma, width, height)
            val out = IntArray(pixels.size)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val idx = y * width + x
                    val localWhite = sampleBackground(bgGrid, x, y, width, height).coerceAtLeast(45f)
                    val normalized = (luma[idx] / localWhite).coerceIn(0f, 1.15f)
                    val contrasted = applyThermalCurve(normalized)
                    // Subtle warm archival paper tint (#FAF8F2) for bright paper vs deep carbon ink (#15181C)
                    val r = (21 + contrasted * 229f).roundToInt().coerceIn(0, 255)
                    val g = (24 + contrasted * 224f).roundToInt().coerceIn(0, 255)
                    val b = (28 + contrasted * 214f).roundToInt().coerceIn(0, 255)
                    out[idx] = Color.rgb(r, g, b)
                }
            }

            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(out, 0, width, 0, 0, width, height)
            }
        } finally {
            if (scaled !== softwareSource && scaled !== source) scaled.recycle()
            if (softwareSource !== source) softwareSource.recycle()
        }
    }

    suspend fun saveVaultBitmap(
        context: Context,
        bitmap: Bitmap,
        prefix: String,
    ): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "vault_media").apply { mkdirs() }
        val file = File(dir, "$prefix-${System.currentTimeMillis()}-${fileSeq.incrementAndGet()}.jpg")
        val scaled = scaleDownIfNeeded(bitmap, MAX_PREVIEW_DIM)
        FileOutputStream(file).use { stream ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        }
        if (scaled !== bitmap) scaled.recycle()
        file.absolutePath
    }

    suspend fun loadBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists() || !file.isFile) return@withContext null
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            if (largest <= 0) return@withContext null
            var sample = 1
            while (largest / sample > MAX_PREVIEW_DIM) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext null
            val orientation =
                runCatching {
                    ExifInterface(file.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            applyExifOrientation(decoded, orientation)
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private fun applyExifOrientation(
        bmp: Bitmap,
        orientation: Int,
    ): Bitmap {
        val degrees =
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        if (degrees == 0f) return bmp
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        if (rotated !== bmp) bmp.recycle()
        return rotated
    }

    fun renderSyntheticDocumentBitmap(sample: DemoDocumentSample): Bitmap {
        val width = 760
        val lineList = sample.rawText.lines().filter { it.isNotBlank() }
        val height = (150 + lineList.size * 34).coerceIn(480, 1200)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        if (sample.isSerialPlate) {
            canvas.drawColor(Color.rgb(218, 222, 226))
            val platePaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(34, 42, 52)
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                }
            canvas.drawRect(24f, 24f, width - 24f, height - 24f, platePaint)
        } else {
            // Simulated warm, slightly faded thermal paper gradient
            canvas.drawColor(Color.rgb(241, 238, 229))
            val shadowPaint = Paint().apply { color = Color.argb(26, 130, 120, 100) }
            canvas.drawRect(0f, height * 0.45f, width.toFloat(), height * 0.72f, shadowPaint)
        }

        val headerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (sample.isSerialPlate) Color.rgb(25, 32, 40) else Color.rgb(58, 62, 68)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 24f
            }
        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (sample.isSerialPlate) Color.rgb(36, 44, 52) else Color.rgb(74, 78, 84)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textSize = 20f
            }

        var y = 78f
        lineList.forEachIndexed { idx, line ->
            val paint = if (idx == 0) headerPaint else bodyPaint
            canvas.drawText(line.take(46), 44f, y, paint)
            y += 34f
        }
        return bmp
    }

    private fun scaleDownIfNeeded(
        bitmap: Bitmap,
        maxDim: Int,
    ): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun estimateLocalPaperWhite(
        luma: FloatArray,
        width: Int,
        height: Int,
    ): FloatArray {
        val grid = FloatArray(GRID_CELLS * GRID_CELLS)
        val cellW = (width / GRID_CELLS.toFloat()).coerceAtLeast(1f)
        val cellH = (height / GRID_CELLS.toFloat()).coerceAtLeast(1f)

        for (gy in 0 until GRID_CELLS) {
            val yStart = (gy * cellH).toInt().coerceIn(0, height - 1)
            val yEnd = (((gy + 1) * cellH).toInt()).coerceIn(yStart + 1, height)
            for (gx in 0 until GRID_CELLS) {
                val xStart = (gx * cellW).toInt().coerceIn(0, width - 1)
                val xEnd = (((gx + 1) * cellW).toInt()).coerceIn(xStart + 1, width)
                grid[gy * GRID_CELLS + gx] =
                    sampleCellWhite(luma, width, intArrayOf(xStart, yStart, xEnd, yEnd))
            }
        }
        return grid
    }

    private fun sampleCellWhite(
        luma: FloatArray,
        width: Int,
        rect: IntArray,
    ): Float {
        val xStart = rect[0]
        val yStart = rect[1]
        val xEnd = rect[2]
        val yEnd = rect[3]
        var maxNearWhite = 60f
        var sumTop = 0f
        var count = 0
        val stepY = ((yEnd - yStart) / 8).coerceAtLeast(1)
        val stepX = ((xEnd - xStart) / 8).coerceAtLeast(1)
        for (y in yStart until yEnd step stepY) {
            for (x in xStart until xEnd step stepX) {
                val v = luma[y * width + x]
                if (v > maxNearWhite) maxNearWhite = v
                sumTop += v
                count++
            }
        }
        val avg = if (count > 0) sumTop / count else 180f
        return (maxNearWhite * 0.72f + avg * 0.28f).coerceAtLeast(75f)
    }

    private fun sampleBackground(
        grid: FloatArray,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
    ): Float {
        val fx = ((x.toFloat() / width) * (GRID_CELLS - 1)).coerceIn(0f, (GRID_CELLS - 1).toFloat())
        val fy = ((y.toFloat() / height) * (GRID_CELLS - 1)).coerceIn(0f, (GRID_CELLS - 1).toFloat())
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        val x1 = (x0 + 1).coerceAtMost(GRID_CELLS - 1)
        val y1 = (y0 + 1).coerceAtMost(GRID_CELLS - 1)
        val tx = fx - x0
        val ty = fy - y0
        val top = grid[y0 * GRID_CELLS + x0] * (1f - tx) + grid[y0 * GRID_CELLS + x1] * tx
        val bottom = grid[y1 * GRID_CELLS + x0] * (1f - tx) + grid[y1 * GRID_CELLS + x1] * tx
        return top * (1f - ty) + bottom * ty
    }

    private fun applyThermalCurve(norm: Float): Float = when {
        norm >= 0.87f -> 1f
        norm <= 0.44f -> 0f
        else -> {
            val t = (norm - 0.44f) / (0.87f - 0.44f)
            // Smoothstep contrast stretch keeps anti-aliased thermal glyphs sharp
            t * t * (3f - 2f * t)
        }
    }
}
