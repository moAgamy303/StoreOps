package com.agamy.storeops.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
data class BestSeller(
    val productId: Long,
    val productName: String,
    val quantitySold: Int,
    val salesTotal: Long,
    val approximateProfit: Long
)
@Dao
interface InvoiceDao {
    @Insert
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Insert
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getInvoice(invoiceId: Long): InvoiceEntity?

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun getItems(invoiceId: Long): List<InvoiceItemEntity>

    @Query("UPDATE invoices SET status = :status WHERE id = :invoiceId")
    suspend fun updateStatus(invoiceId: Long, status: InvoiceStatus)

    @Query(
        """
    SELECT COALESCE(SUM(total), 0)
    FROM invoices
    WHERE status = 'COMPLETED'
      AND createdAt >= :startTime
      AND createdAt < :endTime
    """
    )
    fun observeSalesTotal(
        startTime: Long,
        endTime: Long
    ): Flow<Long>

    @Query(
        """
    SELECT COUNT(*)
    FROM invoices
    WHERE status = 'COMPLETED'
      AND createdAt >= :startTime
      AND createdAt < :endTime
    """
    )
    fun observeInvoiceCount(
        startTime: Long,
        endTime: Long
    ): Flow<Int>

    @Query(
        """
    SELECT
        COALESCE(
            SUM(
                item.lineTotal -
                (item.unitPurchasePrice * item.quantity)
            ),
            0
        )
        -
        COALESCE(
            (
                SELECT SUM(discount)
                FROM invoices
                WHERE status = 'COMPLETED'
                  AND createdAt >= :startTime
                  AND createdAt < :endTime
            ),
            0
        )
    FROM invoice_items AS item
    INNER JOIN invoices AS invoice
        ON invoice.id = item.invoiceId
    WHERE invoice.status = 'COMPLETED'
      AND invoice.createdAt >= :startTime
      AND invoice.createdAt < :endTime
    """
    )
    fun observeApproximateProfit(
        startTime: Long,
        endTime: Long
    ): Flow<Long>

    @Query(
        """
    SELECT * FROM invoices
    ORDER BY createdAt DESC
    LIMIT :limit
    """
    )
    fun observeRecentInvoices(limit: Int): Flow<List<InvoiceEntity>>



    @Query(
        """
    SELECT
        item.productId AS productId,
        MAX(item.productName) AS productName,
        SUM(item.quantity) AS quantitySold,
        SUM(item.lineTotal) AS salesTotal,
        SUM(
            item.lineTotal -
            (item.unitPurchasePrice * item.quantity)
        ) AS approximateProfit
    FROM invoice_items AS item
    INNER JOIN invoices AS invoice
        ON invoice.id = item.invoiceId
    WHERE invoice.status = 'COMPLETED'
      AND invoice.createdAt >= :startTime
      AND invoice.createdAt < :endTime
    GROUP BY item.productId
    ORDER BY quantitySold DESC, salesTotal DESC
    LIMIT :limit
    """
    )
    fun observeBestSellers(
        startTime: Long,
        endTime: Long,
        limit: Int = 5
    ): Flow<List<BestSeller>>
}
