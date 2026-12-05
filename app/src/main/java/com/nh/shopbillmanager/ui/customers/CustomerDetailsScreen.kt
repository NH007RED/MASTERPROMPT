package com.nh.shopbillmanager.ui.customers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.InvoiceStatus
import com.nh.shopbillmanager.ui.components.ConfirmDialog
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@Composable
fun CustomerDetailsScreen(
    customerId: Long,
    onBack: () -> Unit,
    onEditCustomer: (Long) -> Unit,
    onOpenBillDetails: (Long) -> Unit
) {
    val vm = shopViewModel {
        CustomerViewModel(
            it.customerRepository,
            it.invoiceRepository,
            it.paymentRepository,
            it.settingsRepository
        )
    }
    val scope = rememberCoroutineScope()
    val customer by vm.observeCustomer(customerId).collectAsStateWithLifecycle(initialValue = null)
    val invoices by vm.observeCustomerInvoices(customerId).collectAsStateWithLifecycle(initialValue = emptyList())
    val sym by vm.currencySymbol.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val finalizedInvoices = invoices.filter { it.status == InvoiceStatus.FINALIZED }
    val totalPurchase = finalizedInvoices.sumOf { it.grandTotalPaise }
    val totalPaid = finalizedInvoices.sumOf { it.paidAmountPaise }
    val totalDue = finalizedInvoices.sumOf { it.dueAmountPaise }

    if (showDeleteConfirm && customer != null) {
        ConfirmDialog(
            title = "Delete Customer?",
            message = "This will remove ${customer!!.name} from your customer list. Past invoices will still retain the customer name snapshot.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    vm.deleteCustomer(customer!!).onSuccess { onBack() }
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = customer?.name ?: "Customer Details",
                onBack = onBack,
                actions = {
                    if (customer != null) {
                        IconButton(onClick = { onEditCustomer(customerId) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                        }
                    }
                }
            )
        }
    ) { padding ->
        val c = customer
        if (c == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp)
            ) {
                Text("Customer not found.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(c.name, style = MaterialTheme.typography.titleLarge)
                        Text("Mobile: ${c.mobile}", style = MaterialTheme.typography.bodyMedium)
                        if (c.address.isNotBlank()) {
                            Text("Address: ${c.address}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (c.email.isNotBlank()) {
                            Text("Email: ${c.email}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "Added: ${DateUtils.formatDate(c.createdAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryMiniCard("Total Purchase", MoneyUtils.formatCurrency(totalPurchase, sym), Modifier.weight(1f))
                    SummaryMiniCard("Total Paid", MoneyUtils.formatCurrency(totalPaid, sym), Modifier.weight(1f), SuccessGreen)
                    SummaryMiniCard("Outstanding", MoneyUtils.formatCurrency(totalDue, sym), Modifier.weight(1f), if (totalDue > 0) DangerRed else SuccessGreen)
                }
            }

            item {
                Text(
                    "Purchase History (${invoices.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (invoices.isEmpty()) {
                item {
                    Text(
                        "No bills found for this customer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(invoices, key = { it.id }) { inv ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBillDetails(inv.id) },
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
                                Text(inv.invoiceNumber, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    DateUtils.formatDateTime(inv.createdAt),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    MoneyUtils.formatCurrency(inv.grandTotalPaise, sym),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(if (inv.status == InvoiceStatus.DRAFT) "DRAFT" else inv.paymentStatus)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}
