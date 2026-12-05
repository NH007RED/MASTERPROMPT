package com.nh.shopbillmanager.pdf

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.nh.shopbillmanager.data.dao.BestSellingProductRow
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import java.io.OutputStream

object ReportPdfGenerator {

    fun generateSalesReportPdf(
        settings: ShopSettingsEntity,
        periodLabel: String,
        startMillis: Long,
        endMillis: Long,
        summary: SalesSummaryRow,
        bestSelling: List<BestSellingProductRow>,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        val sym = settings.currencySymbol.ifBlank { "₹" }
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            val margin = 36f
            val rightEdge = 595f - margin

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#173B78")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827")
                textSize = 10.5f
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 9.5f
            }
            val rightText = Paint(textPaint).apply { textAlign = Paint.Align.RIGHT }
            val linePaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

            var y = margin + 16f
            canvas.drawText("${settings.shopName} - Sales Report", margin, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Period: $periodLabel (${DateUtils.formatDate(startMillis)} to ${DateUtils.formatDate(endMillis)})",
                margin,
                y,
                mutedPaint
            )
            y += 14f
            canvas.drawLine(margin, y, rightEdge, y, linePaint)
            y += 22f

            fun drawMetric(label: String, value: String) {
                canvas.drawText(label, margin, y, textPaint)
                canvas.drawText(value, rightEdge, y, rightText)
                y += 18f
            }

            canvas.drawText("Financial Summary", margin, y, boldPaint)
            y += 18f
            drawMetric("Total Bills Finalized", summary.billCount.toString())
            drawMetric("Total Sales", MoneyUtils.formatCurrency(summary.totalSalesPaise, sym))
            drawMetric("Total Payments Received", MoneyUtils.formatCurrency(summary.totalPaidPaise, sym))
            drawMetric("Outstanding Due", MoneyUtils.formatCurrency(summary.totalDuePaise, sym))
            drawMetric("Total Discounts", MoneyUtils.formatCurrency(summary.totalDiscountsPaise, sym))
            drawMetric("Total Tax Collected", MoneyUtils.formatCurrency(summary.totalTaxPaise, sym))
            drawMetric("Estimated Gross Profit", MoneyUtils.formatCurrency(summary.estimatedProfitPaise, sym))

            y += 16f
            canvas.drawLine(margin, y, rightEdge, y, linePaint)
            y += 22f

            canvas.drawText("Best-Selling Products", margin, y, boldPaint)
            y += 18f
            if (bestSelling.isEmpty()) {
                canvas.drawText("No sales recorded in this period.", margin, y, mutedPaint)
            } else {
                for ((index, item) in bestSelling.withIndex()) {
                    canvas.drawText("${index + 1}. ${item.productName}", margin, y, textPaint)
                    val qtyText = "${MoneyUtils.formatQuantity(item.totalQtyMilli)} ${item.unit}"
                    canvas.drawText(
                        "$qtyText  |  ${MoneyUtils.formatCurrency(item.totalRevenuePaise, sym)}",
                        rightEdge,
                        y,
                        rightText
                    )
                    y += 18f
                }
            }

            document.finishPage(page)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }
}
