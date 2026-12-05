package com.nh.shopbillmanager.ui.payments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.PaymentMethod
import com.nh.shopbillmanager.ui.components.EmptyStateView
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@Composable
fun PaymentManagementScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBill: (Long) -> Unit
) {
    val vm = shopViewModel {
        PaymentViewModel(it.invoiceRepository, it.paymentRepository, it.settingsRepository)
    }
    val dueInvoices by vm.dueInvoices.collectAsStateWithLifecycle()
    val sym by vm.currencySymbol.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var selectedInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }

    selectedInvoice?.let { inv ->
        var amountText by remember(inv.id) { mutableStateOf(MoneyUtils.paiseToPlainRupees(inv.dueAmountPaise)) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var refText by remember { mutableStateOf("") }
        var notesText by remember { mutableStateOf("") }
        var errMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { selectedInvoice = null },
            title = { Text("Collect Payment • ${inv.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${inv.customerName} • Due: ${MoneyUtils.formatCurrency(inv.dueAmountPaise, sym)}")
                    if (errMsg != null) Text(errMsg!!, color = DangerRed)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errMsg = null },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.all.take(2).forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(PaymentMethod.displayName(m)) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.all.drop(2).forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(PaymentMethod.displayName(m)) })
                        }
                    }
                    if (method != PaymentMethod.CASH) {
                        OutlinedTextField(value = refText, onValueChange = { refText = it }, label = { Text("Reference / UTR") }, singleLine = true)
                    }
                    OutlinedTextField(value = notesText, onValueChange = { notesText = it }, label = { Text("Notes") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val paise = MoneyUtils.rupeesStringToPaise(amountText)
                    if (paise == null || paise <= 0L) {
                        errMsg = "Enter a valid positive amount"
                        return@Button
                    }
                    scope.launch {
                        vm.recordPayment(inv.id, paise, method, refText, notesText)
                            .onSuccess { selectedInvoice = null }
                            .onFailure { errMsg = it.message }
                    }
                }) { Text("Record") }
            },
            dismissButton = {
                TextButton(onClick = { selectedInvoice = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = "Payment Management",
                subtitle = "${dueInvoices.size} pending dues",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Default.History, contentDescription = "Payment History")
                    }
                }
            )
        }
    ) { padding ->
        if (dueInvoices.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.CheckCircle,
                title = "All dues cleared!",
                subtitle = "There are no pending or partial invoices.",
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dueInvoices, key = { it.id }) { inv ->
                    Card(
                        onClick = { onOpenBill(inv.id) },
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
                                Text("${inv.invoiceNumber} • ${inv.customerName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Total: ${MoneyUtils.formatCurrency(inv.grandTotalPaise, sym)} • ${DateUtils.formatDate(inv.createdAt)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Due: ${MoneyUtils.formatCurrency(inv.dueAmountPaise, sym)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DangerRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(onClick = { selectedInvoice = inv }) {
                                Text("Pay")
                            }
                        }
                    }
                }
            }
        }
    }
}
