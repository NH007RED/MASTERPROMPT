package com.nh.shopbillmanager.data.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import kotlinx.coroutines.flow.Flow

data class InvoiceWithItems(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity>
)

data class SalesSummaryRow(
    val totalSalesPaise: Long,
    val totalPaidPaise: Long,
    val totalDuePaise: Long,
    val totalDiscountsPaise: Long,
    val totalTaxPaise: Long,
    val estimatedProfitPaise: Long,
    val billCount: Int
)

data class BestSellingProductRow(
    val productName: String,
    val unit: String,
    val totalQtyMilli: Long,
    val totalRevenuePaise: Long
)

data class DailySalesPoint(
    val dayKey: String,
    val totalSalesPaise: Long
)

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeByCustomer(customerId: Long): Flow<List<InvoiceEntity>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    fun observeWithItems(invoiceId: Long): Flow<InvoiceWithItems?>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getWithItems(invoiceId: Long): InvoiceWithItems?

    @Query("SELECT * FROM invoices WHERE id = :invoiceId")
    suspend fun getById(invoiceId: Long): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE invoiceNumber = :invoiceNumber LIMIT 1")
    suspend fun getByInvoiceNumber(invoiceNumber: String): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE status = 'FINALIZED' AND dueAmountPaise > 0 ORDER BY createdAt DESC")
    fun observeDueInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT COUNT(*) FROM invoices WHERE status = 'FINALIZED'")
    fun observeFinalizedCount(): Flow<Int>

    @Query(
        """
        SELECT COALESCE(SUM(grandTotalPaise), 0)
        FROM invoices
        WHERE status = 'FINALIZED' AND createdAt >= :startMillis AND createdAt <= :endMillis
        """
    )
    fun observeSalesBetween(startMillis: Long, endMillis: Long): Flow<Long>

    @Query(
        """
        SELECT
            COALESCE(SUM(grandTotalPaise), 0) AS totalSalesPaise,
            COALESCE(SUM(paidAmountPaise), 0) AS totalPaidPaise,
            COALESCE(SUM(dueAmountPaise), 0) AS totalDuePaise,
            COALESCE(SUM(itemDiscountTotalPaise + overallDiscountPaise), 0) AS totalDiscountsPaise,
            COALESCE(SUM(taxAmountPaise), 0) AS totalTaxPaise,
            COALESCE(SUM(estimatedProfitPaise), 0) AS estimatedProfitPaise,
            COUNT(*) AS billCount
        FROM invoices
        WHERE status = 'FINALIZED'
        """
    )
    fun observeOverallFinalizedSummary(): Flow<SalesSummaryRow>

    @Query(
        """
        SELECT
            COALESCE(SUM(grandTotalPaise), 0) AS totalSalesPaise,
            COALESCE(SUM(paidAmountPaise), 0) AS totalPaidPaise,
            COALESCE(SUM(dueAmountPaise), 0) AS totalDuePaise,
            COALESCE(SUM(itemDiscountTotalPaise + overallDiscountPaise), 0) AS totalDiscountsPaise,
            COALESCE(SUM(taxAmountPaise), 0) AS totalTaxPaise,
            COALESCE(SUM(estimatedProfitPaise), 0) AS estimatedProfitPaise,
            COUNT(*) AS billCount
        FROM invoices
        WHERE status = 'FINALIZED' AND createdAt >= :startMillis AND createdAt <= :endMillis
        """
    )
    fun observeSalesSummaryBetween(startMillis: Long, endMillis: Long): Flow<SalesSummaryRow>

    @Query(
        """
        SELECT
            ii.productName AS productName,
            ii.unit AS unit,
            COALESCE(SUM(ii.quantityMilli), 0) AS totalQtyMilli,
            COALESCE(SUM(ii.lineTotalPaise), 0) AS totalRevenuePaise
        FROM invoice_items ii
        INNER JOIN invoices i ON ii.invoiceId = i.id
        WHERE i.status = 'FINALIZED' AND i.createdAt >= :startMillis AND i.createdAt <= :endMillis
        GROUP BY ii.productName, ii.unit
        ORDER BY totalRevenuePaise DESC
        LIMIT :limit
        """
    )
    fun observeBestSellingProducts(startMillis: Long, endMillis: Long, limit: Int = 10): Flow<List<BestSellingProductRow>>

    @Query(
        """
        SELECT
            strftime('%m-%d', createdAt / 1000, 'unixepoch', 'localtime') AS dayKey,
            COALESCE(SUM(grandTotalPaise), 0) AS totalSalesPaise
        FROM invoices
        WHERE status = 'FINALIZED' AND createdAt >= :startMillis AND createdAt <= :endMillis
        GROUP BY dayKey
        ORDER BY dayKey ASC
        """
    )
    fun observeDailySalesBetween(startMillis: Long, endMillis: Long): Flow<List<DailySalesPoint>>

    @Query("SELECT * FROM invoices ORDER BY id ASC")
    suspend fun getAllInvoicesOnce(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_items ORDER BY id ASC")
    suspend fun getAllInvoiceItemsOnce(): List<InvoiceItemEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<InvoiceEntity>)

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsByInvoiceId(invoiceId: Long)

    @Query("DELETE FROM invoices WHERE id = :invoiceId AND status = 'DRAFT'")
    suspend fun deleteDraftById(invoiceId: Long)

    @Query("DELETE FROM invoice_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()
}
