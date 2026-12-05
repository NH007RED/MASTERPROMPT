package com.nh.shopbillmanager.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.ui.components.SalesBarChart
import com.nh.shopbillmanager.ui.components.StatCard
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.ui.theme.DarkBlue
import com.nh.shopbillmanager.ui.theme.PrimaryBlue
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.ui.theme.WarningAmber
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils

@Composable
fun DashboardScreen(
    onCreateBill: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenBillDetails: (Long) -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenCustomerDetails: (Long) -> Unit,
    onOpenProducts: () -> Unit,
    onOpenProductDetails: (Long) -> Unit,
    onOpenReports: () -> Unit
) {
    val vm = shopViewModel {
        DashboardViewModel(
            it.invoiceRepository,
            it.customerRepository,
            it.productRepository,
            it.settingsRepository
        )
    }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val sym = state.currencySymbol

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(listOf(PrimaryBlue, DarkBlue))
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.shopName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Offline Business Dashboard",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            Button(
                                onClick = onCreateBill,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = PrimaryBlue
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Bill", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Today's Sales",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = MoneyUtils.formatCurrency(state.todaySalesPaise, sym),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Monthly Sales",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = MoneyUtils.formatCurrency(state.monthlySalesPaise, sym),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // KPI Grid (2x3)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "Total Paid",
                            value = MoneyUtils.formatCurrency(state.totalPaidPaise, sym),
                            icon = Icons.Default.AccountBalanceWallet,
                            accentColor = SuccessGreen,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                        StatCard(
                            title = "Total Due",
                            value = MoneyUtils.formatCurrency(state.totalDuePaise, sym),
                            icon = Icons.Default.Today,
                            accentColor = DangerRed,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenBills
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "Est. Profit",
                            value = MoneyUtils.formatCurrency(state.estimatedProfitPaise, sym),
                            icon = Icons.Default.TrendingUp,
                            accentColor = PrimaryBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenReports
                        )
                        StatCard(
                            title = "Total Bills",
                            value = state.totalBills.toString(),
                            icon = Icons.Default.ReceiptLong,
                            accentColor = DarkBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenBills
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            title = "Customers",
                            value = state.totalCustomers.toString(),
                            icon = Icons.Default.People,
                            accentColor = PrimaryBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCustomers
                        )
                        StatCard(
                            title = "Products",
                            value = state.totalProducts.toString(),
                            icon = Icons.Default.Inventory2,
                            accentColor = CalendarMonthIconColor(),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenProducts
                        )
                    }
                }
            }

            // 7-Day Sales Graph
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "7-Day Sales Trend",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = onOpenReports) {
                                Text("Reports")
                            }
                        }
                        SalesBarChart(points = state.salesGraph)
                    }
                }
            }

            // Low Stock Alerts
            if (state.lowStockProducts.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Low Stock Alerts (${state.lowStockProducts.size})",
                        actionLabel = "View All",
                        onAction = onOpenProducts
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.lowStockProducts, key = { it.id }) { product ->
                            Card(
                                onClick = { onOpenProductDetails(product.id) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.width(175.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.WarningAmber,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = product.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = "Stock: ${MoneyUtils.formatQuantity(product.stockMilli)} ${product.unit}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DangerRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Invoices
            item {
                SectionHeader(
                    title = "Recent Invoices",
                    actionLabel = "All Bills",
                    onAction = onOpenBills
                )
            }
            if (state.recentInvoices.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "No bills yet. Tap 'Create Bill' to generate your first invoice.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.recentInvoices, key = { it.id }) { invoice ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBillDetails(invoice.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${invoice.invoiceNumber} • ${invoice.customerName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = DateUtils.formatDateTime(invoice.createdAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = MoneyUtils.formatCurrency(invoice.grandTotalPaise, sym),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(status = if (invoice.status == "DRAFT") "DRAFT" else invoice.paymentStatus)
                            }
                        }
                    }
                }
            }

            // Recent Customers
            if (state.recentCustomers.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Customers",
                        actionLabel = "All Customers",
                        onAction = onOpenCustomers
                    )
                }
                items(state.recentCustomers, key = { "cust_${it.id}" }) { customer ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCustomerDetails(customer.id) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(customer.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    customer.mobile,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.Default.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthIconColor(): Color = WarningAmber

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}
