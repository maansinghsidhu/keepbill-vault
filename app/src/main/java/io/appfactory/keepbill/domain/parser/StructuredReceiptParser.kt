package io.appfactory.keepbill.domain.parser

import io.appfactory.keepbill.domain.catalog.WarrantyPolicyCatalog
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.ParsedReceiptResult
import io.appfactory.keepbill.domain.model.ParsedSerialPlateResult
import java.util.Locale

/**
 * Pure Kotlin on-device structured extractor for receipts, invoices, and appliance serial plates.
 */
object StructuredReceiptParser {
    private val yearRegex = Regex("""\b(20[1-3]\d)\b""")

    private val knownManufacturers =
        listOf(
            "BOSCH",
            "KITCHENAID",
            "WHIRLPOOL",
            "SAMSUNG",
            "LG",
            "APPLE",
            "DEWALT",
            "MILWAUKEE",
            "MAKITA",
            "MICHELIN",
            "DYSON",
            "MIELE",
            "SONY",
            "DELL",
            "LENOVO",
        )

    private val productHintKeywords =
        listOf("product", "dishwasher", "washer", "mixer", "dryer", "laptop")

    fun parseReceipt(
        rawText: String,
        defaultCurrency: String = "USD",
        fallbackEpochDay: Long = WarrantyDeadlineCalculator.todayEpochDay(),
    ): ParsedReceiptResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return ParsedReceiptResult(currencyCode = defaultCurrency, purchaseEpochDay = fallbackEpochDay)
        }

        val storePreset = WarrantyPolicyCatalog.matchStorePreset(rawText)
        val merchant = storePreset?.canonicalName ?: extractFallbackMerchant(lines)
        val purchaseDay = ReceiptFieldExtractors.extractPurchaseEpochDay(rawText) ?: fallbackEpochDay
        val taxLabels = listOf("sales tax", "tax", "vat", "gst", "hst")
        val taxMinor = ReceiptFieldExtractors.extractLabeledAmount(lines, taxLabels)
        val lineItems = ReceiptFieldExtractors.extractLineItems(lines)
        val resolvedTotal = resolveTotal(lines, lineItems.sumOf { it.totalPriceMinor }, taxMinor)
        val resolvedSubtotal = resolveSubtotal(lines, resolvedTotal, taxMinor)

        val model = ReceiptFieldExtractors.extractFirstMatch(ReceiptFieldExtractors.modelRegex, rawText)
        val serial = ReceiptFieldExtractors.extractFirstMatch(ReceiptFieldExtractors.serialRegex, rawText)
        val category = WarrantyPolicyCatalog.inferCategoryFromText(rawText)
        val returnDays =
            ReceiptFieldExtractors.extractReturnDays(rawText)
                ?: storePreset?.defaultReturnDays
                ?: category.defaultReturnDays
        val warrantyMonths =
            ReceiptFieldExtractors.extractWarrantyMonths(rawText) ?: category.defaultWarrantyMonths

        return ParsedReceiptResult(
            merchant = merchant,
            suggestedTitle = lineItems.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: inferTitle(lines, merchant),
            purchaseEpochDay = purchaseDay,
            currencyCode = ReceiptFieldExtractors.detectCurrency(rawText, defaultCurrency),
            subtotalMinor = resolvedSubtotal,
            taxMinor = taxMinor,
            totalMinor = resolvedTotal,
            returnWindowDays = returnDays,
            warrantyMonths = warrantyMonths,
            modelNumber = model,
            serialNumber = serial,
            sku = ReceiptFieldExtractors.extractFirstMatch(ReceiptFieldExtractors.skuInlineRegex, rawText),
            inferredCategory = category,
            isTaxDeductibleSuggested = isDeductible(category, rawText),
            warrantyClauseSnippet = findClauseSnippet(lines),
            lineItems = lineItems,
            confidence =
            computeConfidence(
                merchant = merchant,
                totalMinor = resolvedTotal,
                hasDate = purchaseDay != fallbackEpochDay,
                hasLines = lineItems.isNotEmpty(),
                hasIdentifier = model.isNotBlank() || serial.isNotBlank(),
            ),
            rawText = rawText,
        )
    }

    fun parseSerialPlate(rawText: String): ParsedSerialPlateResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ParsedSerialPlateResult()

        val upper = rawText.uppercase(Locale.US)
        val manufacturer =
            knownManufacturers.firstOrNull { upper.contains(it) }?.let { raw ->
                raw.lowercase(Locale.US).replaceFirstChar { c -> c.titlecase(Locale.US) }
            } ?: lines.firstOrNull()?.take(24).orEmpty()

        val model = ReceiptFieldExtractors.extractFirstMatch(ReceiptFieldExtractors.modelRegex, rawText)
        val serial = ReceiptFieldExtractors.extractFirstMatch(ReceiptFieldExtractors.serialRegex, rawText)
        val productHint =
            lines
                .firstOrNull { line -> productHintKeywords.any { line.contains(it, ignoreCase = true) } }
                ?.replace(Regex("""^(Product|Type|Item)\s*[:#-]\s*""", RegexOption.IGNORE_CASE), "")
                ?.trim()
                ?: "$manufacturer Appliance".trim()

        val mfgYear = yearRegex.findAll(rawText).mapNotNull { it.groupValues[1].toIntOrNull() }.firstOrNull()
        val score = listOf(manufacturer.isNotBlank(), model.isNotBlank(), serial.isNotBlank()).count { it } / 3f

        return ParsedSerialPlateResult(
            manufacturer = manufacturer,
            productHint = productHint,
            modelNumber = model,
            serialNumber = serial,
            partOrSku = ReceiptFieldExtractors.extractFirstMatch(ReceiptFieldExtractors.skuInlineRegex, rawText),
            manufactureYear = mfgYear,
            inferredCategory = WarrantyPolicyCatalog.inferCategoryFromText(rawText),
            confidence = score.coerceIn(0.25f, 0.98f),
            rawText = rawText,
        )
    }

    private fun resolveTotal(
        lines: List<String>,
        linesSum: Long,
        taxMinor: Long,
    ): Long {
        val labeled = ReceiptFieldExtractors.extractLabeledAmount(lines, listOf("grand total", "amount due", "total"))
        return when {
            labeled > 0L -> labeled
            linesSum > 0L -> linesSum + taxMinor
            else -> ReceiptFieldExtractors.extractLabeledAmount(lines)
        }
    }

    private fun resolveSubtotal(
        lines: List<String>,
        resolvedTotal: Long,
        taxMinor: Long,
    ): Long {
        val subtotal = ReceiptFieldExtractors.extractLabeledAmount(lines, listOf("subtotal", "sub total"))
        return when {
            subtotal > 0L -> subtotal
            resolvedTotal > taxMinor && taxMinor > 0L -> resolvedTotal - taxMinor
            else -> resolvedTotal
        }
    }

    private fun isDeductible(
        category: ItemCategory,
        rawText: String,
    ): Boolean = category == ItemCategory.OFFICE_DEDUCTIBLE ||
        rawText.contains("deductible", ignoreCase = true) ||
        rawText.contains("business", ignoreCase = true)

    private fun findClauseSnippet(lines: List<String>): String = lines
        .firstOrNull { it.contains("warranty", ignoreCase = true) || it.contains("return", ignoreCase = true) }
        .orEmpty()

    private fun extractFallbackMerchant(lines: List<String>): String = lines
        .firstOrNull { line ->
            line.length in 3..42 &&
                !line.contains("date", ignoreCase = true) &&
                !line.matches(Regex("""^[\d\W]+$"""))
        }?.replace(Regex("""#\S+"""), "")
        ?.trim()
        ?.ifBlank { "Store Receipt" } ?: "Store Receipt"

    private fun inferTitle(
        lines: List<String>,
        merchant: String,
    ): String {
        val merchantPrefix = merchant.trim().lowercase()
        val ignoredPrefixes =
            listOf(
                "date",
                "subtotal",
                "total",
                "tax",
                "invoice",
                "receipt",
                "order",
                "register",
                "trans",
                "store",
                "tel",
                "phone",
                "qty",
                "model",
                "serial",
                "s/n",
                "sku",
            )
        return lines.firstOrNull { line ->
            val lower = line.lowercase()
            !line.equals(merchant, ignoreCase = true) &&
                (merchantPrefix.isBlank() || !lower.startsWith(merchantPrefix)) &&
                ignoredPrefixes.none { lower.startsWith(it) } &&
                !Regex("""^\d{2,5}\s+[A-Za-z].*""").matches(line) &&
                line.length >= 4
        } ?: "$merchant Purchase"
    }

    private fun computeConfidence(
        merchant: String,
        totalMinor: Long,
        hasDate: Boolean,
        hasLines: Boolean,
        hasIdentifier: Boolean,
    ): Float {
        var score = 0.25f
        if (merchant.isNotBlank() && merchant != "Store Receipt") score += 0.2f
        if (totalMinor > 0L) score += 0.2f
        if (hasDate) score += 0.15f
        if (hasLines) score += 0.1f
        if (hasIdentifier) score += 0.1f
        return score.coerceIn(0f, 0.99f)
    }
}
