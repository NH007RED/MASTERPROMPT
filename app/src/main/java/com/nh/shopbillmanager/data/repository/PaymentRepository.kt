package com.nh.shopbillmanager.data.repository

import androidx.room.withTransaction
import com.nh.shopbillmanager.data.dao.InvoiceDao
import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.database.ShopDatabase
import com.nh.shopbillmanager.data.entity.InvoiceStatus
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.PaymentStatus
import kotlinx.coroutines.flow.Flow

class PaymentRepository(
    private val database: ShopDatabase,
    private val paymentDao: PaymentDao,
    private val invoiceDao: InvoiceDao
) {
    fun observeAllPayments(): Flow<List<PaymentEntity>> = paymentDao.observeAll()

    fun observePaymentsForInvoice(invoiceId: Long): Flow<List<PaymentEntity>> =
        paymentDao.observeByInvoice(invoiceId)

    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentEntity>> =
        paymentDao.observeByCustomer(customerId)

    suspend fun recordPayment(
        invoiceId: Long,
        amountPaise: Long,
        method: String,
        referenceNumber: String,
        notes: String
    ): Result<Long> = runCatching {
        require(amountPaise > 0L) { "Payment amount must be greater than zero" }

        database.withTransaction {
            val invoice = invoiceDao.getById(invoiceId)
                ?: throw IllegalStateException("Invoice not found")
            require(invoice.status == InvoiceStatus.FINALIZED) {
                "Payments can only be recorded for finalized invoices"
            }
            require(amountPaise <= invoice.dueAmountPaise) {
                "Payment cannot exceed outstanding due amount"
            }

            val now = System.currentTimeMillis()
            val newPaid = invoice.paidAmountPaise + amountPaise
            val newDue = (invoice.grandTotalPaise - newPaid).coerceAtLeast(0L)
            val newPayStatus = if (newDue == 0L) PaymentStatus.PAID else PaymentStatus.PARTIAL

            val paymentId = paymentDao.insert(
                PaymentEntity(
                    invoiceId = invoice.id,
                    customerId = invoice.customerId,
                    invoiceNumber = invoice.invoiceNumber,
                    customerName = invoice.customerName,
                    amountPaise = amountPaise,
                    method = method,
                    referenceNumber = referenceNumber.trim(),
                    notes = notes.trim(),
                    paidAt = now
                )
            )

            invoiceDao.updateInvoice(
                invoice.copy(
                    paidAmountPaise = newPaid,
                    dueAmountPaise = newDue,
                    paymentStatus = newPayStatus,
                    updatedAt = now
                )
            )

            paymentId
        }
    }
}
