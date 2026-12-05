package com.nh.shopbillmanager.domain.usecase

import com.nh.shopbillmanager.domain.model.BillLineDraft
import com.nh.shopbillmanager.domain.model.BillTotals
import com.nh.shopbillmanager.domain.model.CalculatedLine
import com.nh.shopbillmanager.utils.MoneyUtils
import java.math.BigDecimal
import java.math.RoundingMode

object BillingCalculator {

    private val THOUSAND = BigDecimal(1000)
    private val TEN_THOUSAND = BigDecimal(10000)
    private val HUNDRED = BigDecimal(100)

    fun calculateLine(line: BillLineDraft): CalculatedLine {
        val qty = MoneyUtils.milliToBigDecimal(line.quantityMilli)
        val unitPrice = MoneyUtils.paiseToBigDecimal(line.unitPricePaise)
        val purchasePrice = MoneyUtils.paiseToBigDecimal(line.purchasePricePaise)
        val discount = MoneyUtils.paiseToBigDecimal(line.discountPaise)

        val rawSubtotal = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP)
        val clampedDiscount = discount.min(rawSubtotal).max(BigDecimal.ZERO)
        val lineTotal = rawSubtotal.subtract(clampedDiscount).max(BigDecimal.ZERO)

        val costTotal = qty.multiply(purchasePrice).setScale(2, RoundingMode.HALF_UP)
        val lineProfit = lineTotal.subtract(costTotal)

        return CalculatedLine(
            lineSubtotalPaise = MoneyUtils.bigDecimalToPaise(rawSubtotal),
            lineDiscountPaise = MoneyUtils.bigDecimalToPaise(clampedDiscount),
            lineTotalPaise = MoneyUtils.bigDecimalToPaise(lineTotal),
            lineProfitPaise = MoneyUtils.bigDecimalToPaise(lineProfit)
        )
    }

    fun calculateTotals(
        lines: List<BillLineDraft>,
        overallDiscountPaise: Long,
        taxRateBps: Int,
        amountReceivedPaise: Long
    ): BillTotals {
        var subtotalBd = BigDecimal.ZERO
        var itemDiscountBd = BigDecimal.ZERO
        var lineProfitBd = BigDecimal.ZERO

        for (line in lines) {
            val calc = calculateLine(line)
            subtotalBd = subtotalBd.add(MoneyUtils.paiseToBigDecimal(calc.lineSubtotalPaise))
            itemDiscountBd = itemDiscountBd.add(MoneyUtils.paiseToBigDecimal(calc.lineDiscountPaise))
            lineProfitBd = lineProfitBd.add(MoneyUtils.paiseToBigDecimal(calc.lineProfitPaise))
        }

        val afterItemDiscount = subtotalBd.subtract(itemDiscountBd).max(BigDecimal.ZERO)
        val overallDiscountBd = MoneyUtils.paiseToBigDecimal(overallDiscountPaise)
            .min(afterItemDiscount)
            .max(BigDecimal.ZERO)

        val taxableBase = afterItemDiscount.subtract(overallDiscountBd).max(BigDecimal.ZERO)

        val taxAmountBd = if (taxRateBps > 0) {
            taxableBase.multiply(BigDecimal(taxRateBps))
                .divide(TEN_THOUSAND, 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2)
        }

        val grandTotalBd = taxableBase.add(taxAmountBd)
        val receivedBd = MoneyUtils.paiseToBigDecimal(amountReceivedPaise)
            .min(grandTotalBd)
            .max(BigDecimal.ZERO)
        val dueBd = grandTotalBd.subtract(receivedBd).max(BigDecimal.ZERO)
        val totalProfitBd = lineProfitBd.subtract(overallDiscountBd)

        return BillTotals(
            subtotalPaise = MoneyUtils.bigDecimalToPaise(subtotalBd),
            itemDiscountTotalPaise = MoneyUtils.bigDecimalToPaise(itemDiscountBd),
            overallDiscountPaise = MoneyUtils.bigDecimalToPaise(overallDiscountBd),
            taxRateBps = taxRateBps.coerceAtLeast(0),
            taxAmountPaise = MoneyUtils.bigDecimalToPaise(taxAmountBd),
            grandTotalPaise = MoneyUtils.bigDecimalToPaise(grandTotalBd),
            amountReceivedPaise = MoneyUtils.bigDecimalToPaise(receivedBd),
            dueAmountPaise = MoneyUtils.bigDecimalToPaise(dueBd),
            estimatedProfitPaise = MoneyUtils.bigDecimalToPaise(totalProfitBd)
        )
    }
}
