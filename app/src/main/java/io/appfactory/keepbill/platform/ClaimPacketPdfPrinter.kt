package io.appfactory.keepbill.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.TaxYearBundle
import io.appfactory.keepbill.domain.model.VaultItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class ClaimPdfPaints {
    val headerBg = Paint().apply { color = Color.rgb(15, 76, 92) }
    val headerTitle =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 19f
        }
    val headerSub =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 231, 238)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 9.5f
        }
    val sectionLabel =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 76, 92)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 11f
        }
    val body =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 24, 28)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 10.5f
        }
    val mono =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 24, 28)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 10.5f
        }
    val muted =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(78, 85, 94)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 9.5f
        }
    val rule =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 210, 197)
            strokeWidth = 1f
        }
    val boxFill = Paint().apply { color = Color.rgb(246, 244, 238) }
    val amountRight =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 76, 92)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }

    fun drawKeyValue(
        canvas: Canvas,
        label: String,
        value: String,
        y: Float,
        monoVal: Boolean = false,
    ): Float {
        val x = 50f
        canvas.drawText("$label:", x, y, muted)
        canvas.drawText(value.take(54), x + 122f, y, if (monoVal) mono else body)
        return y + 22f
    }
}

/**
 * Generates manufacturer/insurance Claim Packet PDFs (bundling receipt + product photo + serials)
 * and Year-End Deductible Tax Bundle PDFs completely offline via Android PdfDocument.
 */
object ClaimPacketPdfPrinter {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36f

    suspend fun writeClaimPacketPdf(
        context: Context,
        item: VaultItem,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val receiptPath = item.enhancedReceiptImagePath ?: item.receiptImagePath
        var receiptBmp: Bitmap? = null
        var productBmp: Bitmap? = null
        try {
            val paints = ClaimPdfPaints()
            receiptBmp = loadScaledBitmap(receiptPath, 960)
            productBmp = loadScaledBitmap(item.productImagePath, 960)

            drawClaimSummaryPage(doc, item, receiptBmp, productBmp, paints)
            if (receiptBmp != null && productBmp != null) {
                drawSecondaryPhotoPage(doc, "Product & Serial Plate Verification Photo", productBmp, paints)
            }

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            ShareFileHelper.pruneOldExports(dir)
            val safeName = item.title.lowercase(Locale.US).replace(Regex("""[^a-z0-9]+"""), "-").take(28)
            val outFile = File(dir, "keepbill-claim-$safeName-${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            outFile
        } finally {
            runCatching { receiptBmp?.recycle() }
            runCatching { productBmp?.recycle() }
            runCatching { doc.close() }
        }
    }

    suspend fun writeTaxYearBundlePdf(
        context: Context,
        bundle: TaxYearBundle,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val paints = ClaimPdfPaints()
            val chunks = if (bundle.items.isEmpty()) listOf(emptyList()) else bundle.items.chunked(22)
            chunks.forEachIndexed { pageIdx, chunk ->
                drawTaxPage(doc, bundle, chunk, (pageIdx + 1) to chunks.size, paints)
            }
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            ShareFileHelper.pruneOldExports(dir)
            val outFile = File(dir, "keepbill-tax-${bundle.taxYear}-${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            outFile
        } finally {
            runCatching { doc.close() }
        }
    }

    private fun drawClaimSummaryPage(
        doc: PdfDocument,
        item: VaultItem,
        receiptBmp: Bitmap?,
        productBmp: Bitmap?,
        paints: ClaimPdfPaints,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        val canvas = page.canvas

        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 84f, paints.headerBg)
        canvas.drawText("WARRANTY & INSURANCE CLAIM PACKET", MARGIN, 38f, paints.headerTitle)
        val stamped = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("KEEPBILL OFFLINE ARCHIVE  •  GENERATED $stamped", MARGIN, 60f, paints.headerSub)

        var y = drawItemMetadataBox(canvas, item, paints, startY = 110f)
        if (item.notes.isNotBlank()) {
            canvas.drawText("CLAIM NOTES: ${item.notes.take(86)}", MARGIN, y, paints.muted)
            y += 18f
        }
        drawPrimaryProofSection(canvas, item, receiptBmp, productBmp, y to paints)
        doc.finishPage(page)
    }

    private fun drawItemMetadataBox(
        canvas: Canvas,
        item: VaultItem,
        paints: ClaimPdfPaints,
        startY: Float,
    ): Float {
        canvas.drawText("ITEM & PURCHASE PROOF", MARGIN, startY, paints.sectionLabel)
        val boxTop = startY + 10f
        canvas.drawRect(MARGIN, boxTop, PAGE_W - MARGIN, boxTop + 178f, paints.boxFill)

        var rowY = boxTop + 22f
        rowY = paints.drawKeyValue(canvas, "Product / Asset", item.title, rowY)
        rowY = paints.drawKeyValue(canvas, "Merchant / Store", item.merchant, rowY)
        rowY = paints.drawKeyValue(canvas, "Category", item.category.displayName, rowY)
        val purchaseDate = WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay)
        rowY = paints.drawKeyValue(canvas, "Purchase Date", purchaseDate, rowY, monoVal = true)
        val totalLine =
            "${MoneyFormatter.formatMinor(item.totalMinor, item.currencyCode)} " +
                "(Tax ${MoneyFormatter.formatMinor(item.taxMinor, item.currencyCode)})"
        rowY = paints.drawKeyValue(canvas, "Total (Tax Incl.)", totalLine, rowY, monoVal = true)
        val idLine = "M/N: ${item.modelNumber.ifBlank { "—" }}   •   S/N: ${item.serialNumber.ifBlank { "—" }}"
        rowY = paints.drawKeyValue(canvas, "Model / Serial", idLine, rowY, monoVal = true)
        val returnStr = item.returnDeadlineEpochDay?.let { WarrantyDeadlineCalculator.formatEpochDay(it) } ?: "—"
        val warrantyStr = item.warrantyExpiryEpochDay?.let { WarrantyDeadlineCalculator.formatEpochDay(it) } ?: "—"
        paints.drawKeyValue(canvas, "Deadlines", "Return: $returnStr   •   Warranty Ends: $warrantyStr", rowY, true)
        return boxTop + 198f
    }

    private fun drawPrimaryProofSection(
        canvas: Canvas,
        item: VaultItem,
        receiptBmp: Bitmap?,
        productBmp: Bitmap?,
        yAndPaints: Pair<Float, ClaimPdfPaints>,
    ) {
        val (startY, paints) = yAndPaints
        val primaryPhoto = receiptBmp ?: productBmp
        val photoCaption =
            when {
                receiptBmp != null && productBmp != null -> "RECEIPT PROOF PHOTO (PAGE 2: PRODUCT / SERIAL PHOTO)"
                receiptBmp != null -> "ARCHIVAL RECEIPT PROOF PHOTO"
                productBmp != null -> "PRODUCT & SERIAL PLATE PHOTO"
                else -> "ARCHIVAL OCR TRANSCRIPT PROOF"
            }
        canvas.drawText(photoCaption, MARGIN, startY + 6f, paints.sectionLabel)
        val contentY = startY + 18f

        if (primaryPhoto != null) {
            val bounds = RectF(MARGIN, contentY, PAGE_W - MARGIN, PAGE_H - 38f)
            drawFittedBitmap(canvas, primaryPhoto, bounds)
        } else {
            val lines = item.ocrRawText.lines().filter { it.isNotBlank() }.take(18)
            if (lines.isEmpty()) {
                val msg = "No photo attached; purchase proof metadata verified locally."
                canvas.drawText(msg, MARGIN, contentY + 16f, paints.muted)
            } else {
                var textY = contentY + 14f
                for (line in lines) {
                    canvas.drawText(line.take(78), MARGIN, textY, paints.mono)
                    textY += 15f
                }
            }
        }
    }

    private fun drawSecondaryPhotoPage(
        doc: PdfDocument,
        caption: String,
        bitmap: Bitmap,
        paints: ClaimPdfPaints,
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 2).create())
        val canvas = page.canvas
        canvas.drawText(caption.uppercase(Locale.US), MARGIN, 48f, paints.sectionLabel)
        canvas.drawLine(MARGIN, 58f, PAGE_W - MARGIN, 58f, paints.rule)
        drawFittedBitmap(canvas, bitmap, RectF(MARGIN, 74f, PAGE_W - MARGIN, PAGE_H - 36f))
        doc.finishPage(page)
    }

    private fun drawTaxPage(
        doc: PdfDocument,
        bundle: TaxYearBundle,
        chunk: List<VaultItem>,
        pageBounds: Pair<Int, Int>,
        paints: ClaimPdfPaints,
    ) {
        val (pageNum, totalPages) = pageBounds
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        val canvas = page.canvas
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 76f, paints.headerBg)
        canvas.drawText("TAX-DEDUCTIBLE RECEIPT REGISTER (${bundle.taxYear})", MARGIN, 36f, paints.headerTitle)
        val totalFmt = MoneyFormatter.formatMinor(bundle.totalSpendMinor, bundle.currencyCode)
        val taxFmt = MoneyFormatter.formatMinor(bundle.totalTaxMinor, bundle.currencyCode)
        canvas.drawText(
            "Page $pageNum/$totalPages  •  Items: ${bundle.items.size}  •  Total: $totalFmt  •  Tax: $taxFmt",
            MARGIN,
            56f,
            paints.headerSub,
        )

        var y = 104f
        if (chunk.isEmpty()) {
            canvas.drawText("No tax-deductible items logged for ${bundle.taxYear}.", MARGIN, y, paints.body)
        } else {
            chunk.forEach { item ->
                val date = WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay)
                val lineText = "$date  ${item.merchant} — ${item.title}".take(54)
                val amtText = MoneyFormatter.formatMinor(item.totalMinor, item.currencyCode)
                canvas.drawText(lineText, MARGIN, y, paints.body)
                canvas.drawText(amtText, PAGE_W - MARGIN, y, paints.amountRight)
                val taxPart = MoneyFormatter.formatMinor(item.taxMinor, item.currencyCode)
                val catNote = "${item.category.displayName}  •  Tax $taxPart"
                canvas.drawText(catNote, MARGIN, y + 13f, paints.muted)
                y += 30f
                canvas.drawLine(MARGIN, y - 6f, PAGE_W - MARGIN, y - 6f, paints.rule)
            }
        }
        doc.finishPage(page)
    }

    private fun drawFittedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        bounds: RectF,
    ) {
        val maxWidth = bounds.width().coerceAtLeast(1f)
        val maxHeight = bounds.height().coerceAtLeast(1f)
        val ratio = minOf(maxWidth / bitmap.width.toFloat(), maxHeight / bitmap.height.toFloat()).coerceAtMost(1.5f)
        val drawW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val drawH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val leftPx = bounds.left.toInt()
        val topPx = bounds.top.toInt()
        val dest = Rect(leftPx, topPx, leftPx + drawW, topPx + drawH)
        canvas.drawBitmap(bitmap, null, dest, null)
    }

    private fun loadScaledBitmap(
        path: String?,
        maxDim: Int,
    ): Bitmap? {
        val file = if (path.isNullOrBlank()) null else File(path)
        return if (file == null || !file.exists() || !file.isFile) {
            null
        } else {
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                val largest = maxOf(opts.outWidth, opts.outHeight)
                if (largest <= 0) {
                    null
                } else {
                    var sample = 1
                    while (largest / sample > maxDim) sample *= 2
                    BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            } catch (_: OutOfMemoryError) {
                null
            }
        }
    }
}
