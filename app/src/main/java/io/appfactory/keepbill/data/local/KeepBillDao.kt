package io.appfactory.keepbill.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface KeepBillDao {
    @Transaction
    @Query("SELECT * FROM vault_items ORDER BY purchaseEpochDay DESC, id DESC")
    fun observeAllWithLines(): Flow<List<VaultItemWithLines>>

    @Transaction
    @Query("SELECT * FROM vault_items ORDER BY purchaseEpochDay DESC, id DESC")
    suspend fun getAllWithLinesSync(): List<VaultItemWithLines>

    @Transaction
    @Query("SELECT * FROM vault_items WHERE id = :id LIMIT 1")
    suspend fun getWithLinesById(id: Long): VaultItemWithLines?

    @Transaction
    @Query("SELECT * FROM vault_items WHERE id IN (:ids)")
    suspend fun getWithLinesByIds(ids: List<Long>): List<VaultItemWithLines>

    @Query(
        """
        SELECT id FROM vault_items
        WHERE title LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR merchant LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR modelNumber LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR serialNumber LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR sku LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR notes LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR tagsPipe LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR ocrRawText LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
           OR EXISTS (
               SELECT 1 FROM vault_line_items li
               WHERE li.itemId = vault_items.id
                 AND (
                     li.name LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
                     OR li.sku LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
                     OR li.modelNumber LIKE '%' || replace(replace(replace(:query, '\', '\\'), '%', '\%'), '_', '\_') || '%' ESCAPE '\'
                 )
           )
        ORDER BY purchaseEpochDay DESC
        LIMIT :limit
        """,
    )
    suspend fun searchIdsFallback(
        query: String,
        limit: Int = 100,
    ): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(entity: VaultItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(lines: List<VaultLineItemEntity>)

    @Query("DELETE FROM vault_line_items WHERE itemId = :itemId")
    suspend fun deleteLineItemsForItem(itemId: Long)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM vault_items")
    suspend fun deleteAllItems()
}
