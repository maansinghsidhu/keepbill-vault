package io.appfactory.keepbill.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.demo.DemoDocumentSample
import io.appfactory.keepbill.domain.demo.DemoReceiptBench
import io.appfactory.keepbill.domain.parser.StructuredReceiptParser
import io.appfactory.keepbill.platform.ReceiptOcrEngine
import io.appfactory.keepbill.platform.ShareFileHelper
import io.appfactory.keepbill.platform.ThermalInkEnhancer
import io.appfactory.keepbill.ui.screens.capture.BatchShoeboxEntry
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftMapper
import io.appfactory.keepbill.ui.screens.capture.CaptureDraftState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

internal class CaptureCoordinator(
    private val context: Context,
    private val ocrEngine: ReceiptOcrEngine,
    private val vaultRepository: VaultRepository,
) {
    suspend fun prepareDemoDraft(
        sampleId: DemoDocumentId,
    ): Pair<DemoDocumentSample, Bitmap> = withContext(Dispatchers.Default) {
        val sample = DemoReceiptBench.find(sampleId)
        val bmp = ThermalInkEnhancer.renderSyntheticDocumentBitmap(sample)
        sample to bmp
    }

    suspend fun processBitmapToDraft(
        draft: CaptureDraftState,
        bitmap: Bitmap,
        demoHint: DemoDocumentId?,
        isPro: Boolean,
        defaultCurrency: String,
    ): Pair<CaptureDraftState, String> {
        val enhanced = ThermalInkEnhancer.enhanceThermalBitmap(bitmap)
        val ocr = ocrEngine.recognizeBitmap(enhanced, demoHint)
        val isSerialPlate = draft.captureMode == CaptureMode.SERIAL_PLATE
        val baseDraft =
            if (isSerialPlate) {
                val productPath = ThermalInkEnhancer.saveVaultBitmap(context, bitmap, "product")
                if (!enhanced.isRecycled && enhanced !== bitmap) {
                    enhanced.recycle()
                }
                val mergedTranscript =
                    when {
                        draft.ocrRawText.isBlank() -> ocr.rawText
                        ocr.rawText.isBlank() || draft.ocrRawText.contains(ocr.rawText) -> draft.ocrRawText
                        else -> "${draft.ocrRawText}\n[Serial Plate]\n${ocr.rawText}"
                    }
                draft.copy(
                    productBitmap = bitmap,
                    savedProductPath = productPath,
                    ocrRawText = mergedTranscript,
                    ocrEngineName = ocr.engineName,
                    isProcessing = false,
                )
            } else {
                val rawPath = ThermalInkEnhancer.saveVaultBitmap(context, bitmap, "raw")
                val enhPath = ThermalInkEnhancer.saveVaultBitmap(context, enhanced, "enh")
                draft.copy(
                    originalBitmap = bitmap,
                    enhancedBitmap = enhanced,
                    savedReceiptPath = rawPath,
                    savedEnhancedPath = enhPath,
                    ocrRawText = ocr.rawText,
                    ocrEngineName = ocr.engineName,
                    isProcessing = false,
                )
            }
        val populated = applyParser(baseDraft, isPro, ocr.rawText, defaultCurrency)
        val message =
            when {
                isSerialPlate && isPro ->
                    "Serial plate attached & parsed (${ocr.engineName})"
                isSerialPlate ->
                    "Product / serial plate attached (${ocr.engineName})"
                isPro ->
                    "Parsed with ${ocr.engineName} + Pro Vision Extractor"
                else ->
                    "Thermal-ink enhanced (${ocr.engineName}) — review or enable Pro auto-fill"
            }
        return populated to message
    }

    suspend fun decodeUriToBitmap(
        uri: Uri,
        mimeType: String?,
    ): Bitmap? {
        val resolvedMime = mimeType ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val isPdf =
            resolvedMime?.contains("pdf", ignoreCase = true) == true ||
                uri.toString().lowercase().endsWith(".pdf")
        return if (isPdf) {
            ocrEngine.renderPdfFirstPage(context, uri)
        } else {
            ShareFileHelper.loadBitmapFromUri(context, uri)
        }
    }

    suspend fun buildBatchEntries(
        uris: List<Uri>,
        defaultCurrency: String,
    ): List<BatchShoeboxEntry> {
        val added = mutableListOf<BatchShoeboxEntry>()
        for ((idx, uri) in uris.withIndex()) {
            val bmp = ShareFileHelper.loadBitmapFromUri(context, uri) ?: continue
            val enh = ThermalInkEnhancer.enhanceThermalBitmap(bmp)
            val rawPath = ThermalInkEnhancer.saveVaultBitmap(context, bmp, "batch_raw_$idx")
            val enhPath = ThermalInkEnhancer.saveVaultBitmap(context, enh, "batch_enh_$idx")
            val ocr = ocrEngine.recognizeBitmap(enh, null)
            if (!enh.isRecycled && enh !== bmp) enh.recycle()
            if (!bmp.isRecycled) bmp.recycle()
            val parsed =
                withContext(Dispatchers.Default) {
                    StructuredReceiptParser.parseReceipt(ocr.rawText, defaultCurrency)
                }
            added +=
                BatchShoeboxEntry(
                    id = UUID.randomUUID().toString(),
                    label = parsed.suggestedTitle.ifBlank { "Shoebox Doc #${idx + 1}" },
                    rawText = ocr.rawText,
                    receiptImagePath = rawPath,
                    enhancedImagePath = enhPath,
                    parsed = parsed,
                )
        }
        return added
    }

    suspend fun saveDraft(
        draft: CaptureDraftState,
        splitMultiItems: Boolean,
        isPro: Boolean,
    ): Pair<Long?, String> {
        val splitItems =
            if (splitMultiItems && isPro && draft.detectedLines.size > 1) {
                CaptureDraftMapper.splitLinesToVaultItems(draft)
            } else {
                emptyList()
            }
        return if (splitItems.isNotEmpty()) {
            val ids = vaultRepository.upsertMultipleItems(splitItems)
            ids.firstOrNull() to "Split receipt into ${splitItems.size} individual warranties"
        } else {
            val item = CaptureDraftMapper.toVaultItem(draft)
            val savedId = vaultRepository.upsertItem(item)
            savedId to "Filed ${item.title} into archival vault"
        }
    }

    suspend fun appendDraftToQueue(
        draft: CaptureDraftState,
    ): Pair<CaptureDraftState, BatchShoeboxEntry> = withContext(Dispatchers.Default) {
        val raw =
            draft.ocrRawText.ifBlank {
                "${draft.merchant}\n${draft.title}\nDate: ${draft.purchaseDateIso}\nTotal: ${draft.totalText}"
            }
        val parsed = StructuredReceiptParser.parseReceipt(raw, draft.currencyCode)
        val entry =
            BatchShoeboxEntry(
                id = UUID.randomUUID().toString(),
                label = draft.title.ifBlank { parsed.suggestedTitle.ifBlank { "Batch Item" } },
                rawText = raw,
                receiptImagePath = draft.savedReceiptPath,
                enhancedImagePath = draft.savedEnhancedPath,
                parsed = parsed,
            )
        val next = draft.copy(captureMode = CaptureMode.BATCH_SHOEBOX, batchQueue = draft.batchQueue + entry)
        next to entry
    }

    suspend fun commitQueue(queue: List<BatchShoeboxEntry>): Pair<Long?, String> {
        val selected = queue.filter { it.isSelected }
        val items = selected.map { CaptureDraftMapper.batchEntryToVaultItem(it) }
        val ids = vaultRepository.upsertMultipleItems(items)
        return ids.firstOrNull() to "Batch-filed ${items.size} receipts into vault"
    }

    private suspend fun applyParser(
        draft: CaptureDraftState,
        isPro: Boolean,
        rawText: String,
        defaultCurrency: String,
    ): CaptureDraftState {
        if (!isPro || rawText.isBlank()) return draft
        return withContext(Dispatchers.Default) {
            if (draft.captureMode == CaptureMode.SERIAL_PLATE) {
                CaptureDraftMapper.applySerialPlate(draft, StructuredReceiptParser.parseSerialPlate(rawText))
            } else {
                val parsed = StructuredReceiptParser.parseReceipt(rawText, defaultCurrency)
                CaptureDraftMapper.applyParsedReceipt(draft, parsed)
            }
        }
    }
}
