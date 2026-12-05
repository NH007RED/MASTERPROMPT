package com.nh.shopbillmanager.pdf

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.nh.shopbillmanager.data.dao.InvoiceWithItems
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import java.io.FileOutputStream

class InvoicePrintAdapter(
    private val context: Context,
    private val invoiceWithItems: InvoiceWithItems,
    private val settings: ShopSettingsEntity,
    private val format: String
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("${invoiceWithItems.invoice.invoiceNumber}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }
        try {
            FileOutputStream(destination.fileDescriptor).use { out ->
                InvoicePdfGenerator.generatePdfToStream(context, invoiceWithItems, settings, format, out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        }
    }

    companion object {
        fun print(
            context: Context,
            invoiceWithItems: InvoiceWithItems,
            settings: ShopSettingsEntity,
            format: String
        ) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val jobName = "Invoice_${invoiceWithItems.invoice.invoiceNumber}"
            printManager.print(
                jobName,
                InvoicePrintAdapter(context, invoiceWithItems, settings, format),
                PrintAttributes.Builder().build()
            )
        }
    }
}
