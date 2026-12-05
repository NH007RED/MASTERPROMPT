package com.nh.shopbillmanager.domain.model

data class BillLineDraft(
    val localKey: String,
    val productId: Long?,
    val productName: String,
    val productSku: String,
    val unit: String,
    val purchasePricePaise: Long,
    val unitPricePaise: Long,
    val quantityMilli: Long,
    val discountPaise: Long = 0L,
    val availableStockMilli: Long = Long.MAX_VALUE
)

data class CalculatedLine(
    val lineSubtotalPaise: Long,
    val lineDiscountPaise: Long,
    val lineTotalPaise: Long,
    val lineProfitPaise: Long
)

data class BillTotals(
    val subtotalPaise: Long = 0L,
    val itemDiscountTotalPaise: Long = 0L,
    val overallDiscountPaise: Long = 0L,
    val taxRateBps: Int = 0,
    val taxAmountPaise: Long = 0L,
    val grandTotalPaise: Long = 0L,
    val amountReceivedPaise: Long = 0L,
    val dueAmountPaise: Long = 0L,
    val estimatedProfitPaise: Long = 0L
)

enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom")
}
