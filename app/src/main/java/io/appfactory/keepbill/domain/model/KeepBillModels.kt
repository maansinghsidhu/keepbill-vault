package io.appfactory.keepbill.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ItemCategory(
    val displayName: String,
    val defaultReturnDays: Int,
    val defaultWarrantyMonths: Int,
) {
    KITCHEN_APPLIANCE("Kitchen & Appliances", 30, 12),
    ELECTRONICS("Electronics & Computing", 15, 12),
    TOOLS_HARDWARE("Tools & Hardware", 90, 36),
    AUTO_TIRES("Auto & Tires", 30, 48),
    HOME_FURNITURE("Home & Furniture", 30, 24),
    OFFICE_DEDUCTIBLE("Office & Deductible", 30, 12),
    APPAREL_GEAR("Outdoor & Gear", 30, 12),
    OTHER("General Receipt", 30, 12),
}

@Serializable
enum class ClaimStatus(val label: String) {
    NONE("Filed"),
    RETURN_PLANNED("Return Window"),
    CLAIM_PACKET_READY("Claim Ready"),
    SUBMITTED("Submitted"),
    RESOLVED("Resolved"),
}

enum class DeadlineUrgency(
    val glyph: String,
    val label: String,
) {
    RETURN_OPEN("◆ RETURN", "Return Open"),
    URGENT_7D("▲ URGENT", "Urgent <= 7d"),
    EXPIRING_30D("◆ SOON", "Expiring <= 30d"),
    PROTECTED("● SAFE", "Active"),
    EXPIRED("■ ENDED", "Ended"),
}

data class WarrantyTimelineSummary(
    val daysUntilReturn: Long?,
    val daysUntilWarrantyExpiry: Long?,
    val returnFractionRemaining: Float,
    val warrantyFractionRemaining: Float,
    val urgency: DeadlineUrgency,
    val primaryStatusLabel: String,
    val secondaryStatusLabel: String,
    val isIn30dAlertWindow: Boolean,
    val isIn7dAlertWindow: Boolean,
)

@Serializable
data class VaultLineItem(
    val id: Long = 0L,
    val itemId: Long = 0L,
    val name: String,
    val quantity: Int = 1,
    val totalPriceMinor: Long = 0L,
    val category: ItemCategory = ItemCategory.OTHER,
    val warrantyMonths: Int = 12,
    val sku: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
)

@Serializable
data class VaultItem(
    val id: Long = 0L,
    val title: String,
    val merchant: String,
    val category: ItemCategory = ItemCategory.OTHER,
    val currencyCode: String = "USD",
    val subtotalMinor: Long = 0L,
    val taxMinor: Long = 0L,
    val totalMinor: Long = 0L,
    val purchaseEpochDay: Long,
    val returnDeadlineEpochDay: Long? = null,
    val warrantyExpiryEpochDay: Long? = null,
    val modelNumber: String = "",
    val serialNumber: String = "",
    val sku: String = "",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val isTaxDeductible: Boolean = false,
    val claimStatus: ClaimStatus = ClaimStatus.NONE,
    val alert30dEnabled: Boolean = true,
    val alert7dEnabled: Boolean = true,
    val receiptImagePath: String? = null,
    val enhancedReceiptImagePath: String? = null,
    val productImagePath: String? = null,
    val ocrRawText: String = "",
    val lineItems: List<VaultLineItem> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Serializable
data class ParsedLineItem(
    val name: String,
    val quantity: Int = 1,
    val totalPriceMinor: Long = 0L,
    val inferredCategory: ItemCategory = ItemCategory.OTHER,
    val inferredWarrantyMonths: Int = 12,
    val sku: String = "",
)

@Serializable
data class ParsedReceiptResult(
    val merchant: String = "",
    val suggestedTitle: String = "",
    val purchaseEpochDay: Long? = null,
    val currencyCode: String = "USD",
    val subtotalMinor: Long = 0L,
    val taxMinor: Long = 0L,
    val totalMinor: Long = 0L,
    val returnWindowDays: Int = 30,
    val warrantyMonths: Int = 12,
    val modelNumber: String = "",
    val serialNumber: String = "",
    val sku: String = "",
    val inferredCategory: ItemCategory = ItemCategory.OTHER,
    val isTaxDeductibleSuggested: Boolean = false,
    val warrantyClauseSnippet: String = "",
    val lineItems: List<ParsedLineItem> = emptyList(),
    val confidence: Float = 0f,
    val rawText: String = "",
)

@Serializable
data class ParsedSerialPlateResult(
    val manufacturer: String = "",
    val productHint: String = "",
    val modelNumber: String = "",
    val serialNumber: String = "",
    val partOrSku: String = "",
    val manufactureYear: Int? = null,
    val inferredCategory: ItemCategory = ItemCategory.KITCHEN_APPLIANCE,
    val confidence: Float = 0f,
    val rawText: String = "",
)

data class SemanticSearchHit(
    val item: VaultItem,
    val score: Double,
    val matchedConcepts: List<String>,
)

data class VaultRadarSummary(
    val totalItems: Int,
    val openReturnsCount: Int,
    val urgent7dCount: Int,
    val expiring30dCount: Int,
    val activeCoverageCount: Int,
    val protectedTotalMinor: Long,
    val deductibleTotalMinor: Long,
    val currencyCode: String,
)

data class TaxYearBundle(
    val taxYear: Int,
    val currencyCode: String,
    val items: List<VaultItem>,
    val totalSpendMinor: Long,
    val totalTaxMinor: Long,
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Archival Stone"),
    DARK("Vault Obsidian"),
}

data class VaultSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val defaultCurrency: String = "USD",
    val alerts30dEnabled: Boolean = true,
    val alerts7dEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
)

@Serializable
data class VaultBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val defaultCurrency: String = "USD",
    val items: List<VaultItem>,
)

data class PendingAlertCandidate(
    val itemId: Long,
    val title: String,
    val merchant: String,
    val alertKind: String,
    val daysRemaining: Long,
    val deadlineEpochDay: Long,
)
