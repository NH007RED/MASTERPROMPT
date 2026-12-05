package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["invoiceId"]),
        Index(value = ["productId"])
    ]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val invoiceId: Long,
    val productId: Long? = null,
    val productName: String,
    val productSku: String = "",
    val unit: String = "pcs",
    val purchasePricePaise: Long = 0L,
    val unitPricePaise: Long,
    val quantityMilli: Long,
    val discountPaise: Long = 0L,
    val lineTotalPaise: Long,
    val lineProfitPaise: Long = 0L
)
