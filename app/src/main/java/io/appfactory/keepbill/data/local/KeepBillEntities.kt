package io.appfactory.keepbill.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "vault_items",
    indices = [
        Index(value = ["purchaseEpochDay"]),
        Index(value = ["warrantyExpiryEpochDay"]),
        Index(value = ["returnDeadlineEpochDay"]),
        Index(value = ["category"]),
    ],
)
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val merchant: String,
    val category: String,
    val currencyCode: String,
    val subtotalMinor: Long,
    val taxMinor: Long,
    val totalMinor: Long,
    val purchaseEpochDay: Long,
    val returnDeadlineEpochDay: Long?,
    val warrantyExpiryEpochDay: Long?,
    val modelNumber: String,
    val serialNumber: String,
    val sku: String,
    val notes: String,
    val tagsPipe: String,
    val isTaxDeductible: Boolean,
    val claimStatus: String,
    val alert30dEnabled: Boolean,
    val alert7dEnabled: Boolean,
    val receiptImagePath: String?,
    val enhancedReceiptImagePath: String?,
    val productImagePath: String?,
    val ocrRawText: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "vault_line_items",
    foreignKeys = [
        ForeignKey(
            entity = VaultItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["itemId"])],
)
data class VaultLineItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val itemId: Long,
    val name: String,
    val quantity: Int,
    val totalPriceMinor: Long,
    val category: String,
    val warrantyMonths: Int,
    val sku: String,
    val modelNumber: String,
    val serialNumber: String,
)

data class VaultItemWithLines(
    @Embedded
    val item: VaultItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "itemId",
    )
    val lineItems: List<VaultLineItemEntity>,
)
