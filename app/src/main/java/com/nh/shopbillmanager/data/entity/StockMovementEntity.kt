package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["invoiceId"]),
        Index(value = ["createdAt"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val productId: Long,
    val invoiceId: Long? = null,
    val deltaMilli: Long,
    val reason: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object StockReason {
    const val INITIAL_STOCK = "INITIAL_STOCK"
    const val MANUAL_ADJUSTMENT = "MANUAL_ADJUSTMENT"
    const val INVOICE_FINALIZED = "INVOICE_FINALIZED"
    const val INVOICE_CANCELLED = "INVOICE_CANCELLED"
}
