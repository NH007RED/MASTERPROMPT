package com.nh.shopbillmanager.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.nh.shopbillmanager.data.dao.InvoiceWithItems
import com.nh.shopbillmanager.data.entity.ReceiptFormat
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object InvoicePdfGenerator {

    fun generatePdfToStream(
        context: Context,
        invoiceWithItems: InvoiceWithItems,
        settings: ShopSettingsEntity,
        format: String,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        try {
            when (format) {
                ReceiptFormat.THERMAL_58 -> drawThermalReceipt(context, document, invoiceWithItems, settings, pageWidth = 164)
                ReceiptFormat.THERMAL_80 -> drawThermalReceipt(context, document, invoiceWithItems, settings, pageWidth = 226)
                else -> drawA4Invoice(context, document, invoiceWithItems, settings)
            }
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun generateTempPdfFile(
        context: Context,
        invoiceWithItems: InvoiceWithItems,
        settings: ShopSettingsEntity,
        format: String
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeNumber = invoiceWithItems.invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "${safeNumber}_${format}.pdf")
        FileOutputStream(file).use { out ->
            generatePdfToStream(context, invoiceWithItems, settings, format, out)
        }
        return file
    }

    fun getShareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun drawA4Invoice(
        context: Context,
        document: PdfDocument,
        data: InvoiceWithItems,
        settings: ShopSettingsEntity
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2
        val sym = settings.currencySymbol.ifBlank { "₹" }
        val invoice = data.invoice

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#173B78")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#2563EB")
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin

        // Optional Logo
        val logoBitmap = loadLogoBitmap(settings.logoPath)
        var textStartX = margin
        if (logoBitmap != null) {
            val dest = Rect(margin.toInt(), y.toInt(), (margin + 48).toInt(), (y + 48).toInt())
            canvas.drawBitmap(logoBitmap, null, dest, null)
            textStartX = margin + 58f
        }

        canvas.drawText(settings.shopName, textStartX, y + 16f, titlePaint)
        var headerY = y + 30f
        if (settings.address.isNotBlank()) {
            canvas.drawText(settings.address, textStartX, headerY, mutedPaint)
            headerY += 13f
        }
        val contactLine = listOfNotNull(
            settings.mobile.takeIf { it.isNotBlank() }?.let { "Mob: $it" },
            settings.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" }
        ).joinToString("  |  ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, textStartX, headerY, mutedPaint)
            headerY += 13f
        }

        // Right-aligned Invoice badge
        val rightEdge = pageWidth - margin
        val invLabelPaint = Paint(titlePaint).apply { textAlign = Paint.Align.RIGHT; textSize = 15f }
        val rightMuted = Paint(mutedPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("TAX INVOICE", rightEdge, y + 16f, invLabelPaint)
        canvas.drawText("No: ${invoice.invoiceNumber}", rightEdge, y + 32f, rightBold)
        canvas.drawText("Date: ${DateUtils.formatDate(invoice.createdAt)}", rightEdge, y + 46f, rightMuted)

        y = maxOf(headerY, y + 58f) + 12f
        canvas.drawLine(margin, y, rightEdge, y, linePaint)
        y += 16f

        // Customer details
        canvas.drawText("BILL TO:", margin, y, boldPaint)
        y += 14f
        canvas.drawText(invoice.customerName, margin, y, textPaint)
        if (invoice.customerMobile.isNotBlank()) {
            y += 13f
            canvas.drawText("Mobile: ${invoice.customerMobile}", margin, y, mutedPaint)
        }
        if (invoice.customerAddress.isNotBlank()) {
            y += 13f
            canvas.drawText(invoice.customerAddress, margin, y, mutedPaint)
        }

        // Status on right
        canvas.drawText("Status: ${invoice.status} (${invoice.paymentStatus})", rightEdge, y - 14f, rightBold)

        y += 20f

        // Table Header
        val colName = margin + 6f
        val colQty = margin + 250f
        val colRate = margin + 320f
        val colDisc = margin + 400f
        val colTotal = rightEdge - 6f

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(margin, topY, rightEdge, topY + 22f, headerBgPaint)
            val ty = topY + 14.5f
            c.drawText("Item", colName, ty, headerTextPaint)
            c.drawText("Qty", colQty, ty, headerTextPaint)
            c.drawText("Rate", colRate, ty, headerTextPaint)
            c.drawText("Disc", colDisc, ty, headerTextPaint)
            val rightHeader = Paint(headerTextPaint).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("Total", colTotal, ty, rightHeader)
            return topY + 28f
        }

        y = drawTableHeader(canvas, y)
        val rightText = Paint(textPaint).apply { textAlign = Paint.Align.RIGHT }

        for (item in data.items) {
            if (y > pageHeight - 150f) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = drawTableHeader(canvas, margin)
            }
            val name = if (item.productName.length > 34) item.productName.take(32) + ".." else item.productName
            canvas.drawText(name, colName, y + 10f, textPaint)
            canvas.drawText("${MoneyUtils.formatQuantity(item.quantityMilli)} ${item.unit}", colQty, y + 10f, textPaint)
            canvas.drawText(MoneyUtils.formatCurrency(item.unitPricePaise, sym), colRate, y + 10f, textPaint)
            canvas.drawText(MoneyUtils.formatCurrency(item.discountPaise, sym), colDisc, y + 10f, textPaint)
            canvas.drawText(MoneyUtils.formatCurrency(item.lineTotalPaise, sym), colTotal, y + 10f, rightText)
            y += 20f
            canvas.drawLine(margin, y, rightEdge, y, linePaint)
            y += 4f
        }

        y += 14f
        // Summary section
        val labelX = rightEdge - 180f
        fun drawSummaryRow(label: String, value: String, bold: Boolean = false) {
            val p = if (bold) boldPaint else textPaint
            val rp = Paint(p).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(label, labelX, y, p)
            canvas.drawText(value, rightEdge, y, rp)
            y += 16f
        }

        drawSummaryRow("Subtotal", MoneyUtils.formatCurrency(invoice.subtotalPaise, sym))
        val totalDiscount = invoice.itemDiscountTotalPaise + invoice.overallDiscountPaise
        if (totalDiscount > 0L) {
            drawSummaryRow("Discount", "-${MoneyUtils.formatCurrency(totalDiscount, sym)}")
        }
        if (invoice.taxAmountPaise > 0L) {
            drawSummaryRow("Tax (${MoneyUtils.bpsToPercentString(invoice.taxRateBps)}%)", MoneyUtils.formatCurrency(invoice.taxAmountPaise, sym))
        }
        canvas.drawLine(labelX, y - 6f, rightEdge, y - 6f, linePaint)
        y += 6f
        drawSummaryRow("Grand Total", MoneyUtils.formatCurrency(invoice.grandTotalPaise, sym), bold = true)
        drawSummaryRow("Amount Paid", MoneyUtils.formatCurrency(invoice.paidAmountPaise, sym))
        drawSummaryRow("Balance Due", MoneyUtils.formatCurrency(invoice.dueAmountPaise, sym), bold = true)

        if (settings.invoiceFooter.isNotBlank()) {
            val footerPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(settings.invoiceFooter, pageWidth / 2f, pageHeight - margin, footerPaint)
        }

        document.finishPage(page)
    }

    private fun drawThermalReceipt(
        context: Context,
        document: PdfDocument,
        data: InvoiceWithItems,
        settings: ShopSettingsEntity,
        pageWidth: Int
    ) {
        val sym = settings.currencySymbol.ifBlank { "₹" }
        val invoice = data.invoice
        val margin = 8f
        val rightEdge = pageWidth - margin
        val estimatedHeight = (220 + data.items.size * 28).coerceAtLeast(320)

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, estimatedHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val centerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (pageWidth < 200) 9f else 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val centerSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = if (pageWidth < 200) 7f else 8f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = if (pageWidth < 200) 7.5f else 8.5f
            typeface = Typeface.MONOSPACE
        }
        val rightPaint = Paint(leftPaint).apply { textAlign = Paint.Align.RIGHT }
        val boldLeft = Paint(leftPaint).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        val boldRight = Paint(boldLeft).apply { textAlign = Paint.Align.RIGHT }
        val dashPaint = Paint().apply { color = Color.GRAY; strokeWidth = 0.7f }

        var y = 16f
        val cx = pageWidth / 2f
        canvas.drawText(settings.shopName, cx, y, centerBold)
        y += 12f
        if (settings.address.isNotBlank()) {
            canvas.drawText(settings.address.take(32), cx, y, centerSmall)
            y += 10f
        }
        if (settings.mobile.isNotBlank()) {
            canvas.drawText("Ph: ${settings.mobile}", cx, y, centerSmall)
            y += 10f
        }
        if (settings.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${settings.gstin}", cx, y, centerSmall)
            y += 10f
        }

        canvas.drawLine(margin, y, rightEdge, y, dashPaint)
        y += 12f

        canvas.drawText("Bill: ${invoice.invoiceNumber}", margin, y, leftPaint)
        y += 11f
        canvas.drawText("Date: ${DateUtils.formatDateTime(invoice.createdAt)}", margin, y, leftPaint)
        y += 11f
        canvas.drawText("Cust: ${invoice.customerName}", margin, y, leftPaint)
        y += 8f
        canvas.drawLine(margin, y, rightEdge, y, dashPaint)
        y += 12f

        for (item in data.items) {
            canvas.drawText(item.productName.take(26), margin, y, boldLeft)
            y += 11f
            val qtyRate = "${MoneyUtils.formatQuantity(item.quantityMilli)} ${item.unit} x ${MoneyUtils.formatCurrency(item.unitPricePaise, sym)}"
            canvas.drawText(qtyRate, margin, y, leftPaint)
            canvas.drawText(MoneyUtils.formatCurrency(item.lineTotalPaise, sym), rightEdge, y, rightPaint)
            y += 13f
        }

        canvas.drawLine(margin, y, rightEdge, y, dashPaint)
        y += 12f

        canvas.drawText("Subtotal", margin, y, leftPaint)
        canvas.drawText(MoneyUtils.formatCurrency(invoice.subtotalPaise, sym), rightEdge, y, rightPaint)
        y += 11f

        val totalDiscount = invoice.itemDiscountTotalPaise + invoice.overallDiscountPaise
        if (totalDiscount > 0L) {
            canvas.drawText("Discount", margin, y, leftPaint)
            canvas.drawText("-${MoneyUtils.formatCurrency(totalDiscount, sym)}", rightEdge, y, rightPaint)
            y += 11f
        }
        if (invoice.taxAmountPaise > 0L) {
            canvas.drawText("Tax", margin, y, leftPaint)
            canvas.drawText(MoneyUtils.formatCurrency(invoice.taxAmountPaise, sym), rightEdge, y, rightPaint)
            y += 11f
        }

        canvas.drawText("GRAND TOTAL", margin, y, boldLeft)
        canvas.drawText(MoneyUtils.formatCurrency(invoice.grandTotalPaise, sym), rightEdge, y, boldRight)
        y += 12f

        canvas.drawText("Paid", margin, y, leftPaint)
        canvas.drawText(MoneyUtils.formatCurrency(invoice.paidAmountPaise, sym), rightEdge, y, rightPaint)
        y += 11f

        canvas.drawText("Due (${invoice.paymentStatus})", margin, y, leftPaint)
        canvas.drawText(MoneyUtils.formatCurrency(invoice.dueAmountPaise, sym), rightEdge, y, rightPaint)
        y += 16f

        if (settings.invoiceFooter.isNotBlank()) {
            canvas.drawText(settings.invoiceFooter.take(34), cx, y, centerSmall)
        }

        document.finishPage(page)
    }

    private fun loadLogoBitmap(logoPath: String): Bitmap? {
        if (logoPath.isBlank()) return null
        return try {
            val file = File(logoPath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } catch (_: Exception) {
            null
        }
    }
}
