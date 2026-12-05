package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["invoiceId"]),
        Index(value = ["customerId"]),
        Index(value = ["paidAt"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val invoiceId: Long,
    val customerId: Long? = null,
    val invoiceNumber: String = "",
    val customerName: String = "",
    val amountPaise: Long,
    val method: String = PaymentMethod.CASH,
    val referenceNumber: String = "",
    val notes: String = "",
    val paidAt: Long = System.currentTimeMillis()
)

object PaymentMethod {
    const val CASH = "CASH"
    const val UPI = "UPI"
    const val BANK_TRANSFER = "BANK_TRANSFER"
    const val OTHER = "OTHER"

    val all = listOf(CASH, UPI, BANK_TRANSFER, OTHER)

    fun displayName(method: String): String = when (method) {
        CASH -> "Cash"
        UPI -> "UPI"
        BANK_TRANSFER -> "Bank Transfer"
        else -> "Other"
    }
}
