package io.appfactory.keepbill.ui.screens.capture

import android.graphics.Bitmap
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.ParsedLineItem
import io.appfactory.keepbill.domain.model.ParsedReceiptResult
import io.appfactory.keepbill.domain.model.ParsedSerialPlateResult
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultLineItem
import io.appfactory.keepbill.ui.CaptureMode
import kotlinx.serialization.Serializable

@Serializable
data class BatchShoeboxEntry(
    val id: String,
    val label: String,
    val rawText: String,
    val receiptImagePath: String?,
    val enhancedImagePath: String?,
    val parsed: ParsedReceiptResult,
    val isSelected: Boolean = true,
)

@Serializable
data class PersistableCaptureDraft(
    val captureMode: CaptureMode = CaptureMode.RECEIPT,
    val selectedDemoId: DemoDocumentId? = null,
    val savedReceiptPath: String? = null,
    val savedEnhancedPath: String? = null,
    val savedProductPath: String? = null,
    val showEnhancedPreview: Boolean = true,
    val ocrRawText: String = "",
    val ocrEngineName: String = "",
    val merchant: String = "",
    val title: String = "",
    val purchaseDateIso: String = "",
    val currencyCode: String = "USD",
    val subtotalText: String = "",
    val taxText: String = "",
    val totalText: String = "",
    val returnWindowDaysText: String = "30",
    val warrantyMonthsText: String = "12",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val sku: String = "",
    val category: ItemCategory = ItemCategory.OTHER,
    val isTaxDeductible: Boolean = false,
    val notes: String = "",
    val detectedLines: List<ParsedLineItem> = emptyList(),
    val selectedSplitIndices: Set<Int> = emptySet(),
    val parsedReceiptConfidence: Float = 0f,
    val batchQueue: List<BatchShoeboxEntry> = emptyList(),
)

data class CaptureDraftState(
    val captureMode: CaptureMode = CaptureMode.RECEIPT,
    val selectedDemoId: DemoDocumentId? = null,
    val originalBitmap: Bitmap? = null,
    val enhancedBitmap: Bitmap? = null,
    val productBitmap: Bitmap? = null,
    val savedReceiptPath: String? = null,
    val savedEnhancedPath: String? = null,
    val savedProductPath: String? = null,
    val showEnhancedPreview: Boolean = true,
    val ocrRawText: String = "",
    val ocrEngineName: String = "",
    val isProcessing: Boolean = false,
    val merchant: String = "",
    val title: String = "",
    val purchaseDateIso: String = WarrantyDeadlineCalculator.formatEpochDay(WarrantyDeadlineCalculator.todayEpochDay()),
    val currencyCode: String = "USD",
    val subtotalText: String = "",
    val taxText: String = "",
    val totalText: String = "",
    val returnWindowDaysText: String = "30",
    val warrantyMonthsText: String = "12",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val sku: String = "",
    val category: ItemCategory = ItemCategory.OTHER,
    val isTaxDeductible: Boolean = false,
    val notes: String = "",
    val detectedLines: List<ParsedLineItem> = emptyList(),
    val selectedSplitIndices: Set<Int> = emptySet(),
    val parsedReceiptConfidence: Float = 0f,
    val batchQueue: List<BatchShoeboxEntry> = emptyList(),
) {
    val returnWindowDays: Int
        get() = returnWindowDaysText.toIntOrNull()?.coerceIn(0, 3650) ?: 0

    val warrantyMonths: Int
        get() = warrantyMonthsText.toIntOrNull()?.coerceIn(0, 360) ?: 0

    val isPurchaseDateValid: Boolean
        get() = WarrantyDeadlineCalculator.parseIsoDateToEpochDay(purchaseDateIso) != null

    val isTotalValid: Boolean
        get() = MoneyFormatter.isValidMoneyInput(totalText)

    val canSubmitDraft: Boolean
        get() = !isProcessing && isPurchaseDateValid && isTotalValid
}

object CaptureDraftMapper {
    fun toPersistable(
        draft: CaptureDraftState,
        boundedForBinder: Boolean = true,
    ): PersistableCaptureDraft = if (boundedForBinder) {
        PersistableCaptureDraft(
            captureMode = draft.captureMode,
            selectedDemoId = draft.selectedDemoId,
            savedReceiptPath = draft.savedReceiptPath,
            savedEnhancedPath = draft.savedEnhancedPath,
            savedProductPath = draft.savedProductPath,
            showEnhancedPreview = draft.showEnhancedPreview,
            ocrRawText = draft.ocrRawText.take(512),
            ocrEngineName = draft.ocrEngineName.take(64),
            merchant = draft.merchant.take(120),
            title = draft.title.take(160),
            purchaseDateIso = draft.purchaseDateIso.take(16),
            currencyCode = draft.currencyCode.take(3),
            subtotalText = draft.subtotalText.take(24),
            taxText = draft.taxText.take(24),
            totalText = draft.totalText.take(24),
            returnWindowDaysText = draft.returnWindowDaysText.take(6),
            warrantyMonthsText = draft.warrantyMonthsText.take(6),
            modelNumber = draft.modelNumber.take(64),
            serialNumber = draft.serialNumber.take(64),
            sku = draft.sku.take(64),
            category = draft.category,
            isTaxDeductible = draft.isTaxDeductible,
            notes = draft.notes.take(400),
            detectedLines = draft.detectedLines.take(12),
            selectedSplitIndices = draft.selectedSplitIndices.filter { it < 12 }.toSet(),
            parsedReceiptConfidence = draft.parsedReceiptConfidence,
            batchQueue =
            draft.batchQueue.take(12).map { entry ->
                entry.copy(
                    rawText = "",
                    parsed = entry.parsed.copy(rawText = "", lineItems = emptyList()),
                )
            },
        )
    } else {
        PersistableCaptureDraft(
            captureMode = draft.captureMode,
            selectedDemoId = draft.selectedDemoId,
            savedReceiptPath = draft.savedReceiptPath,
            savedEnhancedPath = draft.savedEnhancedPath,
            savedProductPath = draft.savedProductPath,
            showEnhancedPreview = draft.showEnhancedPreview,
            ocrRawText = draft.ocrRawText,
            ocrEngineName = draft.ocrEngineName,
            merchant = draft.merchant,
            title = draft.title,
            purchaseDateIso = draft.purchaseDateIso,
            currencyCode = draft.currencyCode,
            subtotalText = draft.subtotalText,
            taxText = draft.taxText,
            totalText = draft.totalText,
            returnWindowDaysText = draft.returnWindowDaysText,
            warrantyMonthsText = draft.warrantyMonthsText,
            modelNumber = draft.modelNumber,
            serialNumber = draft.serialNumber,
            sku = draft.sku,
            category = draft.category,
            isTaxDeductible = draft.isTaxDeductible,
            notes = draft.notes,
            detectedLines = draft.detectedLines,
            selectedSplitIndices = draft.selectedSplitIndices,
            parsedReceiptConfidence = draft.parsedReceiptConfidence,
            batchQueue = draft.batchQueue,
        )
    }

    fun fromPersistable(p: PersistableCaptureDraft): CaptureDraftState = CaptureDraftState(
        captureMode = p.captureMode,
        selectedDemoId = p.selectedDemoId,
        savedReceiptPath = p.savedReceiptPath,
        savedEnhancedPath = p.savedEnhancedPath,
        savedProductPath = p.savedProductPath,
        showEnhancedPreview = p.showEnhancedPreview,
        ocrRawText = p.ocrRawText,
        ocrEngineName = p.ocrEngineName,
        merchant = p.merchant,
        title = p.title,
        purchaseDateIso =
        p.purchaseDateIso.ifBlank {
            WarrantyDeadlineCalculator.formatEpochDay(WarrantyDeadlineCalculator.todayEpochDay())
        },
        currencyCode = p.currencyCode,
        subtotalText = p.subtotalText,
        taxText = p.taxText,
        totalText = p.totalText,
        returnWindowDaysText = p.returnWindowDaysText,
        warrantyMonthsText = p.warrantyMonthsText,
        modelNumber = p.modelNumber,
        serialNumber = p.serialNumber,
        sku = p.sku,
        category = p.category,
        isTaxDeductible = p.isTaxDeductible,
        notes = p.notes,
        detectedLines = p.detectedLines,
        selectedSplitIndices = p.selectedSplitIndices,
        parsedReceiptConfidence = p.parsedReceiptConfidence,
        batchQueue = p.batchQueue,
    )

    fun applyParsedReceipt(
        current: CaptureDraftState,
        parsed: ParsedReceiptResult,
    ): CaptureDraftState {
        val purchaseDay = parsed.purchaseEpochDay ?: WarrantyDeadlineCalculator.todayEpochDay()
        val lineIndices = parsed.lineItems.indices.toSet()
        return current.copy(
            merchant = parsed.merchant.ifBlank { current.merchant },
            title = parsed.suggestedTitle.ifBlank { current.title },
            purchaseDateIso = WarrantyDeadlineCalculator.formatEpochDay(purchaseDay),
            currencyCode = parsed.currencyCode,
            subtotalText =
            if (parsed.subtotalMinor > 0L) {
                MoneyFormatter.formatMinorPlain(parsed.subtotalMinor)
            } else {
                current.subtotalText
            },
            taxText = if (parsed.taxMinor > 0L) MoneyFormatter.formatMinorPlain(parsed.taxMinor) else current.taxText,
            totalText =
            if (parsed.totalMinor > 0L) {
                MoneyFormatter.formatMinorPlain(parsed.totalMinor)
            } else {
                current.totalText
            },
            returnWindowDaysText = parsed.returnWindowDays.toString(),
            warrantyMonthsText = parsed.warrantyMonths.toString(),
            modelNumber = parsed.modelNumber.ifBlank { current.modelNumber },
            serialNumber = parsed.serialNumber.ifBlank { current.serialNumber },
            sku = parsed.sku.ifBlank { current.sku },
            category = parsed.inferredCategory,
            isTaxDeductible = parsed.isTaxDeductibleSuggested,
            notes = parsed.warrantyClauseSnippet.ifBlank { current.notes },
            detectedLines = parsed.lineItems,
            selectedSplitIndices = lineIndices,
            parsedReceiptConfidence = parsed.confidence,
        )
    }

    fun applySerialPlate(
        current: CaptureDraftState,
        parsed: ParsedSerialPlateResult,
    ): CaptureDraftState {
        val mfgNote = parsed.manufactureYear?.let { "Mfg Year: $it" }
        val updatedNotes =
            when {
                mfgNote == null -> current.notes
                current.notes.contains(mfgNote) -> current.notes
                current.notes.isNotBlank() -> "${current.notes} | $mfgNote"
                else -> mfgNote
            }
        val plateWarrantyMonths =
            io.appfactory.keepbill.domain.parser.ReceiptFieldExtractors
                .extractWarrantyMonths(parsed.rawText)
        val nextWarrantyMonthsText =
            if (plateWarrantyMonths != null &&
                (current.warrantyMonthsText.isBlank() || current.warrantyMonthsText == "12")
            ) {
                plateWarrantyMonths.toString()
            } else {
                current.warrantyMonthsText
            }
        return current.copy(
            merchant = current.merchant.ifBlank { parsed.manufacturer },
            title = current.title.ifBlank { parsed.productHint },
            modelNumber = parsed.modelNumber.ifBlank { current.modelNumber },
            serialNumber = parsed.serialNumber.ifBlank { current.serialNumber },
            sku = parsed.partOrSku.ifBlank { current.sku },
            category = if (current.category == ItemCategory.OTHER) parsed.inferredCategory else current.category,
            warrantyMonthsText = nextWarrantyMonthsText,
            notes = updatedNotes,
            parsedReceiptConfidence = maxOf(current.parsedReceiptConfidence, parsed.confidence),
        )
    }

    fun toVaultItem(draft: CaptureDraftState): VaultItem {
        val purchaseDay =
            WarrantyDeadlineCalculator.parseIsoDateToEpochDay(draft.purchaseDateIso)
                ?: WarrantyDeadlineCalculator.todayEpochDay()
        val totalMinor = MoneyFormatter.parseMajorToMinor(draft.totalText).coerceAtLeast(0L)
        val taxMinor = MoneyFormatter.parseMajorToMinor(draft.taxText).coerceAtLeast(0L)
        val subtotalMinor =
            MoneyFormatter.parseMajorToMinor(draft.subtotalText).takeIf { it > 0L }
                ?: (totalMinor - taxMinor).coerceAtLeast(0L)
        val cleanMerchant = draft.merchant.trim().ifBlank { "Store Receipt" }
        val cleanTitle = draft.title.trim().ifBlank { "$cleanMerchant Purchase" }

        return VaultItem(
            title = cleanTitle,
            merchant = cleanMerchant,
            category = draft.category,
            currencyCode = draft.currencyCode,
            subtotalMinor = subtotalMinor,
            taxMinor = taxMinor,
            totalMinor = totalMinor,
            purchaseEpochDay = purchaseDay,
            returnDeadlineEpochDay = WarrantyDeadlineCalculator.addReturnDays(purchaseDay, draft.returnWindowDays),
            warrantyExpiryEpochDay = WarrantyDeadlineCalculator.addWarrantyMonths(purchaseDay, draft.warrantyMonths),
            modelNumber = draft.modelNumber.trim(),
            serialNumber = draft.serialNumber.trim(),
            sku = draft.sku.trim(),
            notes = draft.notes.trim(),
            tags = listOf(draft.category.name.lowercase()),
            isTaxDeductible = draft.isTaxDeductible,
            receiptImagePath = draft.savedReceiptPath,
            enhancedReceiptImagePath = draft.savedEnhancedPath,
            productImagePath = draft.savedProductPath,
            ocrRawText = draft.ocrRawText,
            lineItems =
            draft.detectedLines.map { line ->
                VaultLineItem(
                    name = line.name,
                    quantity = line.quantity,
                    totalPriceMinor = line.totalPriceMinor,
                    category = line.inferredCategory,
                    warrantyMonths = line.inferredWarrantyMonths,
                    sku = line.sku,
                )
            },
        )
    }

    fun splitLinesToVaultItems(draft: CaptureDraftState): List<VaultItem> {
        val purchaseDay =
            WarrantyDeadlineCalculator.parseIsoDateToEpochDay(draft.purchaseDateIso)
                ?: WarrantyDeadlineCalculator.todayEpochDay()
        val cleanMerchant = draft.merchant.trim().ifBlank { "Store Receipt" }
        return draft.detectedLines
            .mapIndexedNotNull { idx, line ->
                if (idx !in draft.selectedSplitIndices) return@mapIndexedNotNull null
                VaultItem(
                    title = line.name,
                    merchant = cleanMerchant,
                    category = line.inferredCategory,
                    currencyCode = draft.currencyCode,
                    subtotalMinor = line.totalPriceMinor,
                    taxMinor = 0L,
                    totalMinor = line.totalPriceMinor,
                    purchaseEpochDay = purchaseDay,
                    returnDeadlineEpochDay =
                    WarrantyDeadlineCalculator.addReturnDays(purchaseDay, draft.returnWindowDays),
                    warrantyExpiryEpochDay =
                    WarrantyDeadlineCalculator.addWarrantyMonths(purchaseDay, line.inferredWarrantyMonths),
                    sku = line.sku,
                    notes = "Split from multi-item $cleanMerchant receipt",
                    tags = listOf("split_item", line.inferredCategory.name.lowercase()),
                    isTaxDeductible = draft.isTaxDeductible,
                    receiptImagePath = draft.savedReceiptPath,
                    enhancedReceiptImagePath = draft.savedEnhancedPath,
                    productImagePath = draft.savedProductPath,
                    ocrRawText = draft.ocrRawText,
                )
            }
    }

    fun batchEntryToVaultItem(entry: BatchShoeboxEntry): VaultItem {
        val p = entry.parsed
        val purchaseDay = p.purchaseEpochDay ?: WarrantyDeadlineCalculator.todayEpochDay()
        val merchant = p.merchant.ifBlank { "Batch Receipt" }
        return VaultItem(
            title = p.suggestedTitle.ifBlank { "$merchant Receipt" },
            merchant = merchant,
            category = p.inferredCategory,
            currencyCode = p.currencyCode,
            subtotalMinor = p.subtotalMinor,
            taxMinor = p.taxMinor,
            totalMinor = p.totalMinor,
            purchaseEpochDay = purchaseDay,
            returnDeadlineEpochDay = WarrantyDeadlineCalculator.addReturnDays(purchaseDay, p.returnWindowDays),
            warrantyExpiryEpochDay = WarrantyDeadlineCalculator.addWarrantyMonths(purchaseDay, p.warrantyMonths),
            modelNumber = p.modelNumber,
            serialNumber = p.serialNumber,
            sku = p.sku,
            notes = p.warrantyClauseSnippet,
            tags = listOf("batch_shoebox"),
            isTaxDeductible = p.isTaxDeductibleSuggested,
            receiptImagePath = entry.receiptImagePath,
            enhancedReceiptImagePath = entry.enhancedImagePath,
            ocrRawText = entry.rawText,
            lineItems =
            p.lineItems.map { line ->
                VaultLineItem(
                    name = line.name,
                    quantity = line.quantity,
                    totalPriceMinor = line.totalPriceMinor,
                    category = line.inferredCategory,
                    warrantyMonths = line.inferredWarrantyMonths,
                    sku = line.sku,
                )
            },
        )
    }
}
