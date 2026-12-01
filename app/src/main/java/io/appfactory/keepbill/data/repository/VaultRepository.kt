package io.appfactory.keepbill.data.repository

import android.content.Context
import androidx.room.withTransaction
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.data.local.VaultItemEntity
import io.appfactory.keepbill.data.local.VaultItemWithLines
import io.appfactory.keepbill.data.local.VaultLineItemEntity
import io.appfactory.keepbill.domain.export.VaultBackupSerializer
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.SemanticSearchHit
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultLineItem
import io.appfactory.keepbill.domain.search.SemanticSearchEngine
import io.appfactory.keepbill.platform.KeepBillWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

object VaultMapper {
    fun toDomain(rel: VaultItemWithLines): VaultItem {
        val e = rel.item
        return VaultItem(
            id = e.id,
            title = e.title,
            merchant = e.merchant,
            category = runCatching { ItemCategory.valueOf(e.category) }.getOrDefault(ItemCategory.OTHER),
            currencyCode = e.currencyCode,
            subtotalMinor = e.subtotalMinor,
            taxMinor = e.taxMinor,
            totalMinor = e.totalMinor,
            purchaseEpochDay = e.purchaseEpochDay,
            returnDeadlineEpochDay = e.returnDeadlineEpochDay,
            warrantyExpiryEpochDay = e.warrantyExpiryEpochDay,
            modelNumber = e.modelNumber,
            serialNumber = e.serialNumber,
            sku = e.sku,
            notes = e.notes,
            tags = e.tagsPipe.split('|').map { it.trim() }.filter { it.isNotEmpty() },
            isTaxDeductible = e.isTaxDeductible,
            claimStatus = runCatching { ClaimStatus.valueOf(e.claimStatus) }.getOrDefault(ClaimStatus.NONE),
            alert30dEnabled = e.alert30dEnabled,
            alert7dEnabled = e.alert7dEnabled,
            receiptImagePath = e.receiptImagePath,
            enhancedReceiptImagePath = e.enhancedReceiptImagePath,
            productImagePath = e.productImagePath,
            ocrRawText = e.ocrRawText,
            lineItems =
            rel.lineItems.map { line ->
                VaultLineItem(
                    id = line.id,
                    itemId = line.itemId,
                    name = line.name,
                    quantity = line.quantity,
                    totalPriceMinor = line.totalPriceMinor,
                    category =
                    runCatching { ItemCategory.valueOf(line.category) }.getOrDefault(ItemCategory.OTHER),
                    warrantyMonths = line.warrantyMonths,
                    sku = line.sku,
                    modelNumber = line.modelNumber,
                    serialNumber = line.serialNumber,
                )
            },
            createdAtMs = e.createdAtMs,
            updatedAtMs = e.updatedAtMs,
        )
    }

    fun toEntity(item: VaultItem): VaultItemEntity = VaultItemEntity(
        id = item.id,
        title = item.title,
        merchant = item.merchant,
        category = item.category.name,
        currencyCode = item.currencyCode,
        subtotalMinor = item.subtotalMinor,
        taxMinor = item.taxMinor,
        totalMinor = item.totalMinor,
        purchaseEpochDay = item.purchaseEpochDay,
        returnDeadlineEpochDay = item.returnDeadlineEpochDay,
        warrantyExpiryEpochDay = item.warrantyExpiryEpochDay,
        modelNumber = item.modelNumber,
        serialNumber = item.serialNumber,
        sku = item.sku,
        notes = item.notes,
        tagsPipe = item.tags.joinToString("|"),
        isTaxDeductible = item.isTaxDeductible,
        claimStatus = item.claimStatus.name,
        alert30dEnabled = item.alert30dEnabled,
        alert7dEnabled = item.alert7dEnabled,
        receiptImagePath = item.receiptImagePath,
        enhancedReceiptImagePath = item.enhancedReceiptImagePath,
        productImagePath = item.productImagePath,
        ocrRawText = item.ocrRawText,
        createdAtMs = item.createdAtMs,
        updatedAtMs = item.updatedAtMs,
    )

    fun toLineEntity(
        itemId: Long,
        line: VaultLineItem,
    ): VaultLineItemEntity = VaultLineItemEntity(
        id = line.id,
        itemId = itemId,
        name = line.name,
        quantity = line.quantity,
        totalPriceMinor = line.totalPriceMinor,
        category = line.category.name,
        warrantyMonths = line.warrantyMonths,
        sku = line.sku,
        modelNumber = line.modelNumber,
        serialNumber = line.serialNumber,
    )
}

class VaultRepository(
    private val context: Context,
    private val database: KeepBillDatabase,
) {
    private val dao = database.keepBillDao()

    val itemsFlow: Flow<List<VaultItem>> =
        dao.observeAllWithLines().map { list -> list.map { VaultMapper.toDomain(it) } }

    suspend fun getAllItemsSync(): List<VaultItem> = withContext(Dispatchers.IO) {
        dao.getAllWithLinesSync().map { VaultMapper.toDomain(it) }
    }

    suspend fun upsertItem(item: VaultItem): Long = withContext(Dispatchers.IO) {
        val savedId =
            database.withTransaction {
                upsertInsideTransaction(item)
            }
        rebuildFtsIndex(database, dao)
        KeepBillWidgetUpdater.refreshAll(context)
        savedId
    }

    suspend fun upsertMultipleItems(items: List<VaultItem>): List<Long> = withContext(Dispatchers.IO) {
        val ids =
            database.withTransaction {
                items.map { item -> upsertInsideTransaction(item) }
            }
        rebuildFtsIndex(database, dao)
        KeepBillWidgetUpdater.refreshAll(context)
        ids
    }

    suspend fun updateClaimStatus(
        itemId: Long,
        status: ClaimStatus,
    ) = withContext(Dispatchers.IO) {
        val current = dao.getWithLinesById(itemId)?.let { VaultMapper.toDomain(it) } ?: return@withContext
        upsertItem(current.copy(claimStatus = status))
    }

    suspend fun deleteItem(
        itemId: Long,
        pruneOrphanedMedia: Boolean = true,
    ) = withContext(Dispatchers.IO) {
        val removed = dao.getWithLinesById(itemId)
        database.withTransaction {
            dao.deleteItemById(itemId)
        }
        if (pruneOrphanedMedia && removed != null) {
            deleteOrphanedMediaForPaths(
                filesDir = context.filesDir,
                candidatePaths =
                listOfNotNull(
                    removed.item.receiptImagePath,
                    removed.item.enhancedReceiptImagePath,
                    removed.item.productImagePath,
                ),
                remaining = dao.getAllWithLinesSync(),
            )
        }
        rebuildFtsIndex(database, dao)
        KeepBillWidgetUpdater.refreshAll(context)
    }

    suspend fun pruneOrphanedMediaFor(item: VaultItem) = withContext(Dispatchers.IO) {
        pruneOrphanedMediaPaths(
            listOfNotNull(
                item.receiptImagePath,
                item.enhancedReceiptImagePath,
                item.productImagePath,
            ),
        )
    }

    suspend fun pruneOrphanedMediaPaths(candidatePaths: List<String>) = withContext(Dispatchers.IO) {
        if (candidatePaths.isEmpty()) return@withContext
        deleteOrphanedMediaForPaths(
            filesDir = context.filesDir,
            candidatePaths = candidatePaths,
            remaining = dao.getAllWithLinesSync(),
        )
    }

    suspend fun searchFtsKeywords(rawQuery: String): List<VaultItem> = withContext(Dispatchers.IO) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return@withContext getAllItemsSync()
        val ids = database.queryFts5Ids(trimmed) ?: dao.searchIdsFallback(trimmed)
        if (ids.isEmpty()) return@withContext emptyList()
        val byId =
            ids
                .chunked(900)
                .flatMap { chunk -> dao.getWithLinesByIds(chunk) }
                .associateBy { it.item.id }
        ids.mapNotNull { id -> byId[id]?.let { VaultMapper.toDomain(it) } }
    }

    suspend fun searchSemantic(rawQuery: String): List<SemanticSearchHit> = withContext(Dispatchers.IO) {
        val all = getAllItemsSync()
        SemanticSearchEngine.search(rawQuery, all)
    }

    suspend fun importJsonBackup(
        rawJson: String,
        replaceExisting: Boolean = false,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val decoded =
            VaultBackupSerializer.decodeJsonBackup(rawJson).getOrElse {
                return@withContext Result.failure(it)
            }
        val seenIds = mutableSetOf<Long>()
        val imported =
            decoded.items.map { item ->
                val targetId = if (replaceExisting && item.id > 0L && seenIds.add(item.id)) item.id else 0L
                sanitizeImportedPaths(context.filesDir, item).copy(id = targetId)
            }
        database.withTransaction {
            if (replaceExisting) {
                dao.deleteAllItems()
            }
            imported.forEach { upsertInsideTransaction(it) }
        }
        rebuildFtsIndex(database, dao)
        KeepBillWidgetUpdater.refreshAll(context)
        Result.success(imported.size)
    }

    private suspend fun upsertInsideTransaction(item: VaultItem): Long {
        val now = System.currentTimeMillis()
        val stamped =
            item.copy(
                createdAtMs = if (item.createdAtMs > 0L) item.createdAtMs else now,
                updatedAtMs = now,
            )
        val savedId = dao.insertItem(VaultMapper.toEntity(stamped))
        dao.deleteLineItemsForItem(savedId)
        if (stamped.lineItems.isNotEmpty()) {
            val lineEntities = stamped.lineItems.map { VaultMapper.toLineEntity(savedId, it.copy(id = 0L)) }
            dao.insertLineItems(lineEntities)
        }
        return savedId
    }
}

private suspend fun rebuildFtsIndex(
    database: KeepBillDatabase,
    dao: io.appfactory.keepbill.data.local.KeepBillDao,
) {
    val all = dao.getAllWithLinesSync()
    database.rebuildFts5Index(all)
}

private fun deleteOrphanedMediaForPaths(
    filesDir: File,
    candidatePaths: List<String>,
    remaining: List<VaultItemWithLines>,
) {
    if (candidatePaths.isEmpty()) return
    val activePaths =
        remaining
            .flatMap {
                listOfNotNull(
                    it.item.receiptImagePath,
                    it.item.enhancedReceiptImagePath,
                    it.item.productImagePath,
                )
            }.toSet()
    val mediaRoot =
        runCatching { File(filesDir, "vault_media").canonicalPath }
            .getOrNull()
            ?.let { if (it.endsWith(File.separator)) it else it + File.separator }
            ?: return
    candidatePaths.forEach { path ->
        if (path !in activePaths) {
            runCatching {
                val file = File(path)
                if (file.canonicalPath.startsWith(mediaRoot) && file.exists() && file.isFile) {
                    file.delete()
                }
            }
        }
    }
}

private fun sanitizeImportedPaths(
    filesDir: File,
    item: VaultItem,
): VaultItem {
    val mediaRoot =
        runCatching { File(filesDir, "vault_media").canonicalPath }
            .getOrNull()
            ?.let { if (it.endsWith(File.separator)) it else it + File.separator }
    return item.copy(
        receiptImagePath = keepSafeMediaPath(item.receiptImagePath, mediaRoot),
        enhancedReceiptImagePath = keepSafeMediaPath(item.enhancedReceiptImagePath, mediaRoot),
        productImagePath = keepSafeMediaPath(item.productImagePath, mediaRoot),
    )
}

private fun keepSafeMediaPath(
    path: String?,
    mediaRootPrefix: String?,
): String? = if (mediaRootPrefix != null && !path.isNullOrBlank()) {
    val file = File(path)
    runCatching { file.canonicalPath }
        .getOrNull()
        ?.takeIf { it.startsWith(mediaRootPrefix) && file.exists() && file.isFile }
} else {
    null
}
