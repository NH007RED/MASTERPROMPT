package com.nh.shopbillmanager.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyUtils {
    private val indianLocale = Locale("en", "IN")
    private val currencyFormatter = DecimalFormat("#,##,##0.00", DecimalFormatSymbols(indianLocale))
    private val qtyFormatter = DecimalFormat("0.###", DecimalFormatSymbols(Locale.US))

    fun paiseToBigDecimal(paise: Long): BigDecimal =
        BigDecimal.valueOf(paise, 2)

    fun bigDecimalToPaise(amount: BigDecimal): Long =
        amount.multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()

    fun rupeesStringToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) null else bigDecimalToPaise(bd)
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun paiseToPlainRupees(paise: Long): String {
        val bd = paiseToBigDecimal(paise).stripTrailingZeros()
        return if (bd.scale() <= 0) bd.toPlainString() else paiseToBigDecimal(paise).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    fun formatCurrency(paise: Long, symbol: String = "₹"): String {
        val negative = paise < 0
        val absBd = paiseToBigDecimal(kotlin.math.abs(paise))
        val formatted = currencyFormatter.format(absBd)
        return if (negative) "-$symbol$formatted" else "$symbol$formatted"
    }

    fun milliToBigDecimal(milli: Long): BigDecimal =
        BigDecimal.valueOf(milli, 3)

    fun quantityStringToMilli(input: String): Long? {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) null
            else bd.multiply(BigDecimal(1000)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun formatQuantity(milli: Long): String =
        qtyFormatter.format(milliToBigDecimal(milli))

    fun percentStringToBps(input: String): Int? {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return 0
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO || bd > BigDecimal(100)) null
            else bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toInt()
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun bpsToPercentString(bps: Int): String =
        BigDecimal.valueOf(bps.toLong(), 2).stripTrailingZeros().toPlainString()
}
