package com.nh.shopbillmanager.ui.reports

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.domain.model.ReportPeriod
import com.nh.shopbillmanager.pdf.ReportPdfGenerator
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.ui.theme.PrimaryBlue
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import java.util.Calendar

@Composable
fun SalesReportsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vm = shopViewModel { ReportsViewModel(it.invoiceRepository, it.settingsRepository) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val sym = state.settings.currencySymbol.ifBlank { "₹" }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ReportPdfGenerator.generateSalesReportPdf(
                        settings = state.settings,
                        periodLabel = state.period.label,
                        startMillis = state.startMillis,
                        endMillis = state.endMillis,
                        summary = state.summary,
                        bestSelling = state.bestSelling,
                        outputStream = out
                    )
                }
                Toast.makeText(context, "Report PDF exported", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun pickDate(initialMillis: Long, isEndOfDay: Boolean, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day)
                    if (isEndOfDay) {
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                    } else {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }
                }
                onPicked(picked.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = "Sales Reports",
                subtitle = "${DateUtils.formatDate(state.startMillis)} – ${DateUtils.formatDate(state.endMillis)}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        exportPdfLauncher.launch("SalesReport_${state.period.label}.pdf")
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportPeriod.entries) { period ->
                        FilterChip(
                            selected = state.period == period,
                            onClick = { vm.selectPeriod(period) },
                            label = { Text(period.label) }
                        )
                    }
                }
            }

            if (state.period == ReportPeriod.CUSTOM) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pickDate(state.startMillis, false) { start ->
                                    vm.setCustomRange(start, state.endMillis)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("From: ${DateUtils.formatShortDate(state.startMillis)}") }

                        OutlinedButton(
                            onClick = {
                                pickDate(state.endMillis, true) { end ->
                                    vm.setCustomRange(state.startMillis, end)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("To: ${DateUtils.formatShortDate(state.endMillis)}") }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Financial Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ReportMetric("Total Bills", state.summary.billCount.toString())
                        ReportMetric("Total Sales", MoneyUtils.formatCurrency(state.summary.totalSalesPaise, sym), PrimaryBlue)
                        ReportMetric("Payments Received", MoneyUtils.formatCurrency(state.summary.totalPaidPaise, sym), SuccessGreen)
                        ReportMetric("Outstanding Due", MoneyUtils.formatCurrency(state.summary.totalDuePaise, sym), DangerRed)
                        ReportMetric("Total Discounts", MoneyUtils.formatCurrency(state.summary.totalDiscountsPaise, sym))
                        ReportMetric("Total Tax", MoneyUtils.formatCurrency(state.summary.totalTaxPaise, sym))
                        ReportMetric("Est. Gross Profit", MoneyUtils.formatCurrency(state.summary.estimatedProfitPaise, sym), SuccessGreen)
                    }
                }
            }

            item {
                Text("Best-Selling Products", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (state.bestSelling.isEmpty()) {
                item {
                    Text(
                        "No finalized sales in this period.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                itemsIndexed(state.bestSelling) { idx, item ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${item.productName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Qty Sold: ${MoneyUtils.formatQuantity(item.totalQtyMilli)} ${item.unit}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                MoneyUtils.formatCurrency(item.totalRevenuePaise, sym),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
