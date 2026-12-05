package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["status"]),
        Index(value = ["createdAt"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val invoiceNumber: String,
    val customerId: Long? = null,
    val customerName: String = "Walk-in Customer",
    val customerMobile: String = "",
    val customerAddress: String = "",
    val status: String = InvoiceStatus.DRAFT,
    val paymentStatus: String = PaymentStatus.PENDING,
    val subtotalPaise: Long = 0L,
    val itemDiscountTotalPaise: Long = 0L,
    val overallDiscountPaise: Long = 0L,
    val taxRateBps: Int = 0,
    val taxAmountPaise: Long = 0L,
    val grandTotalPaise: Long = 0L,
    val paidAmountPaise: Long = 0L,
    val dueAmountPaise: Long = 0L,
    val estimatedProfitPaise: Long = 0L,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val finalizedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

object InvoiceStatus {
    const val DRAFT = "DRAFT"
    const val FINALIZED = "FINALIZED"
    const val CANCELLED = "CANCELLED"
}

object PaymentStatus {
    const val PAID = "PAID"
    const val PARTIAL = "PARTIAL"
    const val PENDING = "PENDING"
    const val CANCELLED = "CANCELLED"
}
