package io.appfactory.keepbill.data.local

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VaultItemEntity::class,
        VaultLineItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class KeepBillDatabase : RoomDatabase() {
    abstract fun keepBillDao(): KeepBillDao

    /**
     * Rebuilds the SQLite FTS5 virtual table over all stored receipts, serials, and line notes.
     * Gracefully degrades to SQLite LIKE search if a runtime SQLite build lacks FTS5.
     */
    fun rebuildFts5Index(items: List<VaultItemWithLines>): Boolean = try {
        val db = openHelper.writableDatabase
        ensureFts5Table(db)
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM vault_fts")
            insertFts5Entries(db, items)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        true
    } catch (_: SQLiteException) {
        false
    }

    private fun insertFts5Entries(
        db: SupportSQLiteDatabase,
        items: List<VaultItemWithLines>,
    ) {
        db.compileStatement(
            """
                INSERT INTO vault_fts (
                    item_id, title, merchant, category,
                    model_serial_sku, notes_tags, ocr_text
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { stmt ->
            for (entry in items) {
                val item = entry.item
                val lineNames = entry.lineItems.joinToString(" ") { "${it.name} ${it.sku} ${it.modelNumber}" }
                stmt.clearBindings()
                stmt.bindLong(1, item.id)
                stmt.bindString(2, item.title)
                stmt.bindString(3, item.merchant)
                stmt.bindString(4, item.category)
                stmt.bindString(5, "${item.modelNumber} ${item.serialNumber} ${item.sku}")
                stmt.bindString(6, "${item.notes} ${item.tagsPipe.replace('|', ' ')} $lineNames")
                stmt.bindString(7, item.ocrRawText)
                stmt.executeInsert()
            }
        }
    }

    /**
     * Queries the FTS5 virtual table using BM25 ranking; returns matching item IDs.
     * Returns null when FTS5 is unavailable or syntax fails so caller falls back to Room LIKE.
     */
    fun queryFts5Ids(
        rawQuery: String,
        limit: Int = 100,
    ): List<Long>? {
        val tokens =
            rawQuery
                .lowercase()
                .replace(Regex("""[^a-z0-9\s]"""), " ")
                .trim()
                .split(Regex("""\s+"""))
                .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        val matchExpr = tokens.joinToString(" ") { "$it*" }
        return try {
            val db = openHelper.readableDatabase
            val ids = mutableListOf<Long>()
            db
                .query(
                    """
                    SELECT item_id FROM vault_fts
                    WHERE vault_fts MATCH ?
                    ORDER BY bm25(vault_fts)
                    LIMIT ?
                    """.trimIndent(),
                    arrayOf(matchExpr, limit),
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        ids += cursor.getLong(0)
                    }
                }
            ids
        } catch (_: SQLiteException) {
            null
        }
    }

    companion object {
        @Volatile
        private var instance: KeepBillDatabase? = null

        fun getInstance(context: Context): KeepBillDatabase = instance ?: synchronized(this) {
            instance ?: buildDatabase(context.applicationContext).also { instance = it }
        }

        @VisibleForTesting
        internal fun closeAndResetForTests() {
            synchronized(this) {
                runCatching { instance?.close() }
                instance = null
            }
        }

        private fun buildDatabase(context: Context): KeepBillDatabase = Room
            .databaseBuilder(
                context,
                KeepBillDatabase::class.java,
                "keepbill_vault.db",
            ).addCallback(
                object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        runCatching { ensureFts5Table(db) }
                    }
                },
            ).build()

        internal fun ensureFts5Table(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS vault_fts USING fts5(
                    item_id UNINDEXED,
                    title,
                    merchant,
                    category,
                    model_serial_sku,
                    notes_tags,
                    ocr_text,
                    tokenize = 'unicode61'
                )
                """.trimIndent(),
            )
        }
    }
}
