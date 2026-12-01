package io.appfactory.keepbill.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

data class OcrScanOutput(
    val rawText: String,
    val engineName: String,
    val confidence: Float,
)

/**
 * Dual-flavor on-device OCR abstraction for receipts, invoices, and appliance serial plates.
 * - `foss`: 100% open-source local adaptive contrast/ink projection + demo/manual extractor.
 * - `play`: Bundled Google ML Kit Text Recognition v2 (100% on-device).
 */
interface ReceiptOcrEngine {
    val engineDisplayName: String

    suspend fun recognizeBitmap(
        bitmap: Bitmap,
        demoHint: DemoDocumentId? = null,
    ): OcrScanOutput

    suspend fun renderPdfFirstPage(
        context: Context,
        pdfUri: Uri,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val descriptor = context.contentResolver.openFileDescriptor(pdfUri, "r") ?: return@withContext null
            descriptor.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@withContext null
                    renderer.openPage(0).use(::renderScaledPdfPage)
                }
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IllegalStateException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
    }
}

private fun renderScaledPdfPage(page: PdfRenderer.Page): Bitmap? {
    if (page.width <= 0 || page.height <= 0) return null
    val maxDim = maxOf(page.width, page.height).toFloat()
    val scale = (1600f / maxDim).coerceIn(1f, 3f)
    val outW = (page.width * scale).toInt().coerceAtLeast(1)
    val outH = (page.height * scale).toInt().coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    return try {
        bmp.eraseColor(android.graphics.Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bmp
    } catch (_: IllegalStateException) {
        bmp.recycle()
        null
    } catch (_: IllegalArgumentException) {
        bmp.recycle()
        null
    }
}
