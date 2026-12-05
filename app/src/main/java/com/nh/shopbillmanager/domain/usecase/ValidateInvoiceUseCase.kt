package com.nh.shopbillmanager.domain.usecase

import com.nh.shopbillmanager.domain.model.BillLineDraft
import com.nh.shopbillmanager.domain.model.BillTotals

class ValidateInvoiceUseCase {
    operator fun invoke(
        invoiceNumber: String,
        lines: List<BillLineDraft>,
        totals: BillTotals,
        amountReceivedPaise: Long,
        isFinalizing: Boolean
    ): String? {
        if (invoiceNumber.trim().isEmpty()) {
            return "Invoice number cannot be empty"
        }
        if (lines.isEmpty()) {
            return "Add at least one product to the bill"
        }
        for (line in lines) {
            if (line.quantityMilli <= 0L) {
                return "Quantity for ${line.productName} must be greater than zero"
            }
            if (line.unitPricePaise < 0L) {
                return "Price for ${line.productName} cannot be negative"
            }
            if (isFinalizing && line.productId != null && line.quantityMilli > line.availableStockMilli) {
                return "Insufficient stock for ${line.productName}"
            }
        }
        if (amountReceivedPaise < 0L) {
            return "Amount received cannot be negative"
        }
        if (isFinalizing && amountReceivedPaise > totals.grandTotalPaise) {
            return "Amount received cannot exceed grand total"
        }
        return null
    }
}
