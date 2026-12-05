package com.nh.shopbillmanager

import com.nh.shopbillmanager.domain.model.BillLineDraft
import com.nh.shopbillmanager.domain.usecase.BillingCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingCalculatorTest {

    @Test
    fun calculatesLineAndInvoiceTotalsWithExactPrecision() {
        val lines = listOf(
            BillLineDraft(
                localKey = "1",
                productId = 1L,
                productName = "Rice",
                productSku = "R01",
                unit = "kg",
                purchasePricePaise = 4000L, // ₹40.00
                unitPricePaise = 5500L,     // ₹55.00
                quantityMilli = 2500L,      // 2.5 kg => ₹137.50
                discountPaise = 750L        // ₹7.50 => ₹130.00
            ),
            BillLineDraft(
                localKey = "2",
                productId = 2L,
                productName = "Oil",
                productSku = "O01",
                unit = "L",
                purchasePricePaise = 10000L, // ₹100.00
                unitPricePaise = 12000L,     // ₹120.00
                quantityMilli = 1000L,       // 1 L => ₹120.00
                discountPaise = 0L
            )
        )

        val totals = BillingCalculator.calculateTotals(
            lines = lines,
            overallDiscountPaise = 1000L, // ₹10.00
            taxRateBps = 500,             // 5%
            amountReceivedPaise = 20000L  // ₹200.00
        )

        // Subtotal = 137.50 + 120.00 = 257.50 (25750)
        assertEquals(25750L, totals.subtotalPaise)
        // Item discount = 7.50 (750)
        assertEquals(750L, totals.itemDiscountTotalPaise)
        // Taxable = 257.50 - 7.50 - 10.00 = 240.00
        // Tax 5% of 240.00 = 12.00 (1200)
        assertEquals(1200L, totals.taxAmountPaise)
        // Grand total = 240.00 + 12.00 = 252.00 (25200)
        assertEquals(25200L, totals.grandTotalPaise)
        // Due = 252.00 - 200.00 = 52.00 (5200)
        assertEquals(5200L, totals.dueAmountPaise)
    }
}
