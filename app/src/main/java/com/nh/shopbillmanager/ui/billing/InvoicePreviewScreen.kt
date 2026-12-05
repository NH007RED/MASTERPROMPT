package com.nh.shopbillmanager.ui.billing

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.ReceiptFormat
import com.nh.shopbillmanager.pdf.InvoicePdfGenerator
import com.nh.shopbillmanager.pdf.InvoicePrintAdapter
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils

@Composable
fun InvoicePreviewScreen(
    invoiceId: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vm = shopViewModel {
        BillingViewModel(
            it.invoiceRepository,
            it.customerRepository,
            it.productRepository,
            it.paymentRepository,
            it.settingsRepository
        )
    }
    val data by vm.observeInvoiceWithItems(invoiceId).collectAsStateWithLifecycle(initialValue = null)
    val settings by vm.settings.collectAsStateWithLifecycle()
    var selectedFormat by remember { mutableStateOf(ReceiptFormat.A4) }

    LaunchedEffect(settings.defaultReceiptFormat) {
        selectedFormat = settings.defaultReceiptFormat
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val d = data
        if (uri != null && d != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    InvoicePdfGenerator.generatePdfToStream(context, d, settings, selectedFormat, out)
                }
                Toast.makeText(context, "PDF saved successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save PDF: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = "Invoice Preview",
                subtitle = data?.invoice?.invoiceNumber,
                onBack = onBack
            )
        }
    ) { padding ->
        val d = data
        if (d == null) {
            Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                Text("Loading invoice...")
            }
            return@Scaffold
        }
        val inv = d.invoice
        val sym = settings.currencySymbol.ifBlank { "₹" }
        val isThermal = selectedFormat != ReceiptFormat.A4

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Format selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedFormat == ReceiptFormat.A4,
                    onClick = { selectedFormat = ReceiptFormat.A4 },
                    label = { Text("A4 Invoice") }
                )
                FilterChip(
                    selected = selectedFormat == ReceiptFormat.THERMAL_58,
                    onClick = { selectedFormat = ReceiptFormat.THERMAL_58 },
                    label = { Text("58mm Receipt") }
                )
                FilterChip(
                    selected = selectedFormat == ReceiptFormat.THERMAL_80,
                    onClick = { selectedFormat = ReceiptFormat.THERMAL_80 },
                    label = { Text("80mm Receipt") }
                )
            }

            // Paper Preview Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                val previewWidth = when (selectedFormat) {
                    ReceiptFormat.THERMAL_58 -> 240.dp
                    ReceiptFormat.THERMAL_80 -> 300.dp
                    else -> 600.dp
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .width(previewWidth)
                            .background(Color.White)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val ff = if (isThermal) FontFamily.Monospace else FontFamily.Default
                        Text(
                            text = settings.shopName,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = ff,
                            color = Color(0xFF173B78)
                        )
                        if (settings.address.isNotBlank()) {
                            Text(settings.address, style = MaterialTheme.typography.bodyMedium, fontFamily = ff, color = Color.DarkGray)
                        }
                        if (settings.mobile.isNotBlank()) {
                            Text("Ph: ${settings.mobile}", style = MaterialTheme.typography.bodyMedium, fontFamily = ff, color = Color.DarkGray)
                        }
                        if (settings.gstin.isNotBlank()) {
                            Text("GSTIN: ${settings.gstin}", style = MaterialTheme.typography.bodyMedium, fontFamily = ff, color = Color.DarkGray)
                        }

                        HorizontalDivider(color = Color.LightGray)
                        Text("Invoice: ${inv.invoiceNumber}", fontWeight = FontWeight.Bold, fontFamily = ff, color = Color.Black)
                        Text("Date: ${DateUtils.formatDateTime(inv.createdAt)}", fontFamily = ff, color = Color.DarkGray)
                        Text("Customer: ${inv.customerName}", fontFamily = ff, color = Color.Black)
                        HorizontalDivider(color = Color.LightGray)

                        d.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${item.productName} (${MoneyUtils.formatQuantity(item.quantityMilli)} ${item.unit})",
                                    fontFamily = ff,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    MoneyUtils.formatCurrency(item.lineTotalPaise, sym),
                                    fontFamily = ff,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black
                                )
                            }
                        }

                        HorizontalDivider(color = Color.LightGray)
                        PreviewRow("Subtotal", MoneyUtils.formatCurrency(inv.subtotalPaise, sym), ff)
                        val totalDisc = inv.itemDiscountTotalPaise + inv.overallDiscountPaise
                        if (totalDisc > 0L) PreviewRow("Discount", "-${MoneyUtils.formatCurrency(totalDisc, sym)}", ff)
                        if (inv.taxAmountPaise > 0L) PreviewRow("Tax", MoneyUtils.formatCurrency(inv.taxAmountPaise, sym), ff)
                        PreviewRow("Grand Total", MoneyUtils.formatCurrency(inv.grandTotalPaise, sym), ff, bold = true)
                        PreviewRow("Paid", MoneyUtils.formatCurrency(inv.paidAmountPaise, sym), ff)
                        PreviewRow("Due (${inv.paymentStatus})", MoneyUtils.formatCurrency(inv.dueAmountPaise, sym), ff, bold = true)

                        if (settings.invoiceFooter.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(settings.invoiceFooter, fontFamily = ff, color = Color.Gray)
                        }
                    }
                }
            }

            // Action bar: Save PDF, Share PDF, Print
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { savePdfLauncher.launch("${inv.invoiceNumber}_${selectedFormat}.pdf") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save")
                }
                OutlinedButton(
                    onClick = {
                        try {
                            val file = InvoicePdfGenerator.generateTempPdfFile(context, d, settings, selectedFormat)
                            val uri = InvoicePdfGenerator.getShareUri(context, file)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Invoice PDF"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share")
                }
                Button(
                    onClick = { InvoicePrintAdapter.print(context, d, settings, selectedFormat) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Print")
                }
            }
        }
    }
}

@Composable
private fun PreviewRow(label: String, value: String, ff: FontFamily, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontFamily = ff, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = Color.Black)
        Text(value, fontFamily = ff, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = Color.Black)
    }
}
