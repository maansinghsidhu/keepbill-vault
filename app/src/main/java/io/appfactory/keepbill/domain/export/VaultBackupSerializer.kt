package io.appfactory.keepbill.domain.export

import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.TaxYearBundle
import io.appfactory.keepbill.domain.model.VaultBackupPayload
import io.appfactory.keepbill.domain.model.VaultItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Pure Kotlin portable JSON & CSV serializer + year-end deductible tax bundler.
 */
object VaultBackupSerializer {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encodeJsonBackup(
        items: List<VaultItem>,
        defaultCurrency: String = "USD",
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String {
        val payload =
            VaultBackupPayload(
                schemaVersion = 1,
                exportedAtMs = exportedAtMs,
                defaultCurrency = defaultCurrency,
                items = items,
            )
        return json.encodeToString(payload)
    }

    private const val MAX_JSON_IMPORT_CHARS = 10 * 1024 * 1024
    private const val MAX_IMPORT_ITEMS = 5_000

    fun decodeJsonBackup(rawJson: String): Result<VaultBackupPayload> = runCatching {
        require(rawJson.length <= MAX_JSON_IMPORT_CHARS) { "Backup JSON exceeds 10 MB limit." }
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Backup JSON is empty." }
        val decoded = json.decodeFromString<VaultBackupPayload>(trimmed)
        require(decoded.schemaVersion >= 1) { "Unsupported backup schema version." }
        require(decoded.items.size <= MAX_IMPORT_ITEMS) {
            "Backup exceeds maximum $MAX_IMPORT_ITEMS item limit."
        }
        val sanitized = decoded.items.map { sanitizeImportedItem(it) }
        decoded.copy(items = sanitized)
    }

    private fun sanitizeImportedItem(item: VaultItem): VaultItem {
        val safePurchase = WarrantyDeadlineCalculator.clampEpochDay(item.purchaseEpochDay)
        val safeReturn = item.returnDeadlineEpochDay?.let { WarrantyDeadlineCalculator.clampEpochDay(it) }
        val safeWarranty = item.warrantyExpiryEpochDay?.let { WarrantyDeadlineCalculator.clampEpochDay(it) }
        return item.copy(
            title = item.title.trim().ifBlank { "Imported Receipt" }.take(120),
            merchant = item.merchant.trim().ifBlank { "Store" }.take(80),
            currencyCode =
            item.currencyCode
                .trim()
                .uppercase()
                .filter { it in 'A'..'Z' }
                .take(3)
                .let { if (it.length == 3) it else "USD" },
            subtotalMinor = item.subtotalMinor.coerceIn(0L, 1_000_000_000L),
            taxMinor = item.taxMinor.coerceIn(0L, 1_000_000_000L),
            totalMinor = item.totalMinor.coerceIn(0L, 1_000_000_000L),
            purchaseEpochDay = safePurchase,
            returnDeadlineEpochDay = safeReturn,
            warrantyExpiryEpochDay = safeWarranty,
            modelNumber = item.modelNumber.trim().take(64),
            serialNumber = item.serialNumber.trim().take(64),
            sku = item.sku.trim().take(64),
            notes = item.notes.trim().take(1000),
            tags = item.tags.map { it.trim().take(32) }.filter { it.isNotEmpty() }.take(16),
            ocrRawText = item.ocrRawText.take(4096),
            lineItems =
            item.lineItems.take(64).map { line ->
                line.copy(
                    name = line.name.trim().ifBlank { "Line Item" }.take(120),
                    quantity = line.quantity.coerceIn(1, 9999),
                    totalPriceMinor = line.totalPriceMinor.coerceIn(0L, 1_000_000_000L),
                    warrantyMonths = line.warrantyMonths.coerceIn(0, 360),
                    sku = line.sku.trim().take(64),
                    modelNumber = line.modelNumber.trim().take(64),
                    serialNumber = line.serialNumber.trim().take(64),
                )
            },
        )
    }

    fun encodeCsvRegister(items: List<VaultItem>): String {
        val header =
            "id,title,merchant,category,purchase_date,return_deadline,warranty_expiry," +
                "currency,subtotal,tax,total,model_number,serial_number,sku,tax_deductible,claim_status,notes"
        val rows =
            items.map { item ->
                listOf(
                    item.id.toString(),
                    csvCell(item.title),
                    csvCell(item.merchant),
                    csvCell(item.category.displayName),
                    WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay),
                    item.returnDeadlineEpochDay?.let { WarrantyDeadlineCalculator.formatEpochDay(it) }.orEmpty(),
                    item.warrantyExpiryEpochDay?.let { WarrantyDeadlineCalculator.formatEpochDay(it) }.orEmpty(),
                    csvCell(item.currencyCode),
                    MoneyFormatter.formatMinorPlain(item.subtotalMinor),
                    MoneyFormatter.formatMinorPlain(item.taxMinor),
                    MoneyFormatter.formatMinorPlain(item.totalMinor),
                    csvCell(item.modelNumber),
                    csvCell(item.serialNumber),
                    csvCell(item.sku),
                    if (item.isTaxDeductible) "YES" else "NO",
                    csvCell(item.claimStatus.label),
                    csvCell(item.notes),
                ).joinToString(",")
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun buildTaxYearBundle(
        items: List<VaultItem>,
        taxYear: Int,
        defaultCurrency: String = "USD",
    ): TaxYearBundle {
        val deductible =
            items
                .filter { it.isTaxDeductible && WarrantyDeadlineCalculator.taxYearOf(it.purchaseEpochDay) == taxYear }
                .sortedBy { it.purchaseEpochDay }
        val currency = deductible.firstOrNull()?.currencyCode ?: defaultCurrency
        return TaxYearBundle(
            taxYear = taxYear,
            currencyCode = currency,
            items = deductible,
            totalSpendMinor = deductible.sumOf { it.totalMinor },
            totalTaxMinor = deductible.sumOf { it.taxMinor },
        )
    }

    fun encodeTaxYearCsv(bundle: TaxYearBundle): String {
        val header =
            "tax_year,purchase_date,merchant,item_title,category," +
                "currency,subtotal,tax,total,model,serial,notes"
        val rows =
            bundle.items.map { item ->
                listOf(
                    bundle.taxYear.toString(),
                    WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay),
                    csvCell(item.merchant),
                    csvCell(item.title),
                    csvCell(item.category.displayName),
                    csvCell(item.currencyCode),
                    MoneyFormatter.formatMinorPlain(item.subtotalMinor),
                    MoneyFormatter.formatMinorPlain(item.taxMinor),
                    MoneyFormatter.formatMinorPlain(item.totalMinor),
                    csvCell(item.modelNumber),
                    csvCell(item.serialNumber),
                    csvCell(item.notes),
                ).joinToString(",")
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    private val formulaPrefixes = setOf('=', '+', '-', '@', '\t', '\r')

    private fun csvCell(raw: String): String {
        val clean = raw.replace("\r", " ").replace("\n", " ")
        val firstChar = clean.firstOrNull()
        val firstNonSpace = clean.trimStart().firstOrNull()
        val formulaSafe =
            if (firstChar in formulaPrefixes || firstNonSpace in formulaPrefixes) {
                "'$clean"
            } else {
                clean
            }
        return "\"${formulaSafe.replace("\"", "\"\"")}\""
    }
}
