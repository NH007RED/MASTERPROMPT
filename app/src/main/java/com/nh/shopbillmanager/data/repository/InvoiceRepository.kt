package com.nh.shopbillmanager.data.repository

import androidx.room.withTransaction
import com.nh.shopbillmanager.data.dao.BestSellingProductRow
import com.nh.shopbillmanager.data.dao.DailySalesPoint
import com.nh.shopbillmanager.data.dao.InvoiceDao
import com.nh.shopbillmanager.data.dao.InvoiceWithItems
import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.dao.ProductDao
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.dao.ShopSettingsDao
import com.nh.shopbillmanager.data.dao.StockMovementDao
import com.nh.shopbillmanager.data.database.ShopDatabase
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.InvoiceStatus
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.PaymentStatus
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import com.nh.shopbillmanager.data.entity.StockReason
import kotlinx.coroutines.flow.Flow

data class DraftItemInput(
    val productId: Long?,
    val productName: String,
    val productSku: String,
    val unit: String,
    val purchasePricePaise: Long,
    val unitPricePaise: Long,
    val quantityMilli: Long,
    val discountPaise: Long,
    val lineTotalPaise: Long,
    val lineProfitPaise: Long
)

data class SaveInvoiceRequest(
    val existingInvoiceId: Long? = null,
    val invoiceNumber: String,
    val customerId: Long?,
    val customerName: String,
    val customerMobile: String,
    val customerAddress: String,
    val items: List<DraftItemInput>,
    val subtotalPaise: Long,
    val itemDiscountTotalPaise: Long,
    val overallDiscountPaise: Long,
    val taxRateBps: Int,
    val taxAmountPaise: Long,
    val grandTotalPaise: Long,
    val amountReceivedPaise: Long,
    val paymentMethod: String,
    val paymentReference: String,
    val estimatedProfitPaise: Long,
    val notes: String,
    val finalize: Boolean
)

class InvoiceRepository(
    private val database: ShopDatabase,
    private val invoiceDao: InvoiceDao,
    private val productDao: ProductDao,
    private val paymentDao: PaymentDao,
    private val stockMovementDao: StockMovementDao,
    private val shopSettingsDao: ShopSettingsDao
) {
    fun observeAll(): Flow<List<InvoiceEntity>> = invoiceDao.observeAll()

    fun observeRecent(limit: Int = 5): Flow<List<InvoiceEntity>> = invoiceDao.observeRecent(limit)

    fun observeByCustomer(customerId: Long): Flow<List<InvoiceEntity>> =
        invoiceDao.observeByCustomer(customerId)

    fun observeWithItems(invoiceId: Long): Flow<InvoiceWithItems?> =
        invoiceDao.observeWithItems(invoiceId)

    fun observeDueInvoices(): Flow<List<InvoiceEntity>> = invoiceDao.observeDueInvoices()

    fun observeFinalizedCount(): Flow<Int> = invoiceDao.observeFinalizedCount()

    fun observeSalesBetween(startMillis: Long, endMillis: Long): Flow<Long> =
        invoiceDao.observeSalesBetween(startMillis, endMillis)

    fun observeOverallSummary(): Flow<SalesSummaryRow> =
        invoiceDao.observeOverallFinalizedSummary()

    fun observeSalesSummaryBetween(startMillis: Long, endMillis: Long): Flow<SalesSummaryRow> =
        invoiceDao.observeSalesSummaryBetween(startMillis, endMillis)

    fun observeBestSellingProducts(startMillis: Long, endMillis: Long, limit: Int = 10): Flow<List<BestSellingProductRow>> =
        invoiceDao.observeBestSellingProducts(startMillis, endMillis, limit)

    fun observeDailySalesBetween(startMillis: Long, endMillis: Long): Flow<List<DailySalesPoint>> =
        invoiceDao.observeDailySalesBetween(startMillis, endMillis)

    suspend fun getWithItems(invoiceId: Long): InvoiceWithItems? =
        invoiceDao.getWithItems(invoiceId)

    suspend fun generateNextInvoiceNumber(): String {
        val settings = shopSettingsDao.getSettingsOnce() ?: ShopSettingsEntity()
        var seq = settings.nextInvoiceSequence
        var candidate = "${settings.invoicePrefix}-${seq.toString().padStart(4, '0')}"
        while (invoiceDao.getByInvoiceNumber(candidate) != null) {
            seq += 1
            candidate = "${settings.invoicePrefix}-${seq.toString().padStart(4, '0')}"
        }
        return candidate
    }

    suspend fun saveInvoice(request: SaveInvoiceRequest): Result<Long> = runCatching {
        require(request.items.isNotEmpty()) { "Add at least one item to the bill" }
        require(request.grandTotalPaise >= 0L) { "Grand total cannot be negative" }
        require(request.amountReceivedPaise >= 0L) { "Amount received cannot be negative" }
        if (request.finalize) {
            require(request.amountReceivedPaise <= request.grandTotalPaise) {
                "Amount received cannot exceed grand total"
            }
        }

        database.withTransaction {
            val now = System.currentTimeMillis()
            val existing = request.existingInvoiceId?.let { invoiceDao.getById(it) }
            if (existing != null && existing.status != InvoiceStatus.DRAFT) {
                throw IllegalStateException("Only draft invoices can be edited")
            }

            val duplicateNumber = invoiceDao.getByInvoiceNumber(request.invoiceNumber.trim())
            if (duplicateNumber != null && duplicateNumber.id != existing?.id) {
                throw IllegalStateException("Invoice number ${request.invoiceNumber} already exists")
            }

            if (request.finalize) {
                // Validate stock availability for all tracked products before deducting
                val groupedQty = request.items
                    .filter { it.productId != null }
                    .groupBy { it.productId!! }
                    .mapValues { entry -> entry.value.sumOf { it.quantityMilli } }

                for ((productId, requiredQty) in groupedQty) {
                    val product = productDao.getById(productId)
                        ?: throw IllegalStateException("Product #$productId no longer exists")
                    if (product.stockMilli < requiredQty) {
                        throw IllegalStateException(
                            "Insufficient stock for ${product.name}. Available: ${product.stockMilli / 1000.0} ${product.unit}"
                        )
                    }
                }
            }

            val paidPaise = if (request.finalize) request.amountReceivedPaise else 0L
            val duePaise = if (request.finalize) (request.grandTotalPaise - paidPaise).coerceAtLeast(0L) else request.grandTotalPaise
            val payStatus = when {
                !request.finalize -> PaymentStatus.PENDING
                duePaise == 0L -> PaymentStatus.PAID
                paidPaise > 0L -> PaymentStatus.PARTIAL
                else -> PaymentStatus.PENDING
            }

            val invoiceEntity = InvoiceEntity(
                id = existing?.id ?: 0L,
                invoiceNumber = request.invoiceNumber.trim(),
                customerId = request.customerId,
                customerName = request.customerName.ifBlank { "Walk-in Customer" },
                customerMobile = request.customerMobile.trim(),
                customerAddress = request.customerAddress.trim(),
                status = if (request.finalize) InvoiceStatus.FINALIZED else InvoiceStatus.DRAFT,
                paymentStatus = payStatus,
                subtotalPaise = request.subtotalPaise,
                itemDiscountTotalPaise = request.itemDiscountTotalPaise,
                overallDiscountPaise = request.overallDiscountPaise,
                taxRateBps = request.taxRateBps,
                taxAmountPaise = request.taxAmountPaise,
                grandTotalPaise = request.grandTotalPaise,
                paidAmountPaise = paidPaise,
                dueAmountPaise = duePaise,
                estimatedProfitPaise = request.estimatedProfitPaise,
                notes = request.notes.trim(),
                createdAt = existing?.createdAt ?: now,
                finalizedAt = if (request.finalize) now else null,
                updatedAt = now
            )

            val invoiceId = if (existing == null) {
                invoiceDao.insertInvoice(invoiceEntity)
            } else {
                invoiceDao.updateInvoice(invoiceEntity)
                invoiceDao.deleteItemsByInvoiceId(existing.id)
                existing.id
            }

            val itemEntities = request.items.map { item ->
                InvoiceItemEntity(
                    invoiceId = invoiceId,
                    productId = item.productId,
                    productName = item.productName,
                    productSku = item.productSku,
                    unit = item.unit,
                    purchasePricePaise = item.purchasePricePaise,
                    unitPricePaise = item.unitPricePaise,
                    quantityMilli = item.quantityMilli,
                    discountPaise = item.discountPaise,
                    lineTotalPaise = item.lineTotalPaise,
                    lineProfitPaise = item.lineProfitPaise
                )
            }
            invoiceDao.insertItems(itemEntities)

            if (request.finalize) {
                // Deduct stock once on finalization
                for (item in request.items) {
                    val pid = item.productId ?: continue
                    productDao.adjustStock(pid, -item.quantityMilli, now)
                    stockMovementDao.insert(
                        StockMovementEntity(
                            productId = pid,
                            invoiceId = invoiceId,
                            deltaMilli = -item.quantityMilli,
                            reason = StockReason.INVOICE_FINALIZED,
                            notes = "Sold in ${invoiceEntity.invoiceNumber}",
                            createdAt = now
                        )
                    )
                }

                // Record payment if any amount received
                if (paidPaise > 0L) {
                    paymentDao.insert(
                        PaymentEntity(
                            invoiceId = invoiceId,
                            customerId = request.customerId,
                            invoiceNumber = invoiceEntity.invoiceNumber,
                            customerName = invoiceEntity.customerName,
                            amountPaise = paidPaise,
                            method = request.paymentMethod,
                            referenceNumber = request.paymentReference.trim(),
                            notes = "Payment at billing",
                            paidAt = now
                        )
                    )
                }
            }

            // Advance sequence if this was a newly created invoice
            if (existing == null) {
                val settings = shopSettingsDao.getSettingsOnce() ?: ShopSettingsEntity()
                shopSettingsDao.upsert(
                    settings.copy(nextInvoiceSequence = settings.nextInvoiceSequence + 1L)
                )
            }

            invoiceId
        }
    }

    suspend fun cancelFinalizedInvoice(invoiceId: Long): Result<Unit> = runCatching {
        database.withTransaction {
            val withItems = invoiceDao.getWithItems(invoiceId)
                ?: throw IllegalStateException("Invoice not found")
            val invoice = withItems.invoice
            if (invoice.status != InvoiceStatus.FINALIZED) {
                throw IllegalStateException("Only finalized invoices can be cancelled")
            }

            val now = System.currentTimeMillis()
            // Restore stock for each item
            for (item in withItems.items) {
                val pid = item.productId ?: continue
                val productExists = productDao.getById(pid) != null
                if (productExists) {
                    productDao.adjustStock(pid, item.quantityMilli, now)
                    stockMovementDao.insert(
                        StockMovementEntity(
                            productId = pid,
                            invoiceId = invoice.id,
                            deltaMilli = item.quantityMilli,
                            reason = StockReason.INVOICE_CANCELLED,
                            notes = "Restored from cancelled ${invoice.invoiceNumber}",
                            createdAt = now
                        )
                    )
                }
            }

            invoiceDao.updateInvoice(
                invoice.copy(
                    status = InvoiceStatus.CANCELLED,
                    paymentStatus = PaymentStatus.CANCELLED,
                    dueAmountPaise = 0L,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteDraftInvoice(invoiceId: Long): Result<Unit> = runCatching {
        val invoice = invoiceDao.getById(invoiceId)
            ?: throw IllegalStateException("Invoice not found")
        require(invoice.status == InvoiceStatus.DRAFT) {
            "Finalized or cancelled invoices cannot be deleted"
        }
        invoiceDao.deleteDraftById(invoiceId)
    }
}
