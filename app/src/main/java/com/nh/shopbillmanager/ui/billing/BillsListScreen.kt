package com.nh.shopbillmanager.ui.billing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.InvoiceStatus
import com.nh.shopbillmanager.ui.components.EmptyStateView
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils

@Composable
fun BillsListScreen(
    onCreateBill: () -> Unit,
    onBillClick: (Long) -> Unit
) {
    val vm = shopViewModel {
        BillingViewModel(
            it.invoiceRepository,
            it.customerRepository,
            it.productRepository,
            it.paymentRepository,
            it.settingsRepository
        )
    }
    val invoices by vm.filteredInvoices.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val filter by vm.statusFilter.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₹" }

    val filters = listOf("ALL", "FINALIZED", "DUE", "DRAFT", "CANCELLED")

    Scaffold(
        topBar = {
            ShopTopBar(
                title = "All Bills",
                subtitle = "${invoices.size} invoices"
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateBill) {
                Icon(Icons.Default.Add, contentDescription = "Create Bill")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { vm.searchQuery.value = it },
                placeholder = { Text("Search invoice # or customer") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { vm.statusFilter.value = f },
                        label = { Text(f) }
                    )
                }
            }

            if (invoices.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.ReceiptLong,
                    title = "No bills found",
                    subtitle = "Create a new invoice to track sales and payments.",
                    action = {
                        Button(onClick = onCreateBill) { Text("Create Bill") }
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(invoices, key = { it.id }) { inv ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBillClick(inv.id) },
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
                                    Text(inv.invoiceNumber, style = MaterialTheme.typography.titleMedium)
                                    Text(inv.customerName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        DateUtils.formatDateTime(inv.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        MoneyUtils.formatCurrency(inv.grandTotalPaise, sym),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (inv.status == InvoiceStatus.FINALIZED && inv.dueAmountPaise > 0L) {
                                        Text(
                                            "Due: ${MoneyUtils.formatCurrency(inv.dueAmountPaise, sym)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DangerRed
                                        )
                                    }
                                    StatusBadge(
                                        status = if (inv.status == InvoiceStatus.FINALIZED) inv.paymentStatus else inv.status
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
