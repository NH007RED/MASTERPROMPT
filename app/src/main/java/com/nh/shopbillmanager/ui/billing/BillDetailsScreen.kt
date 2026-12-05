package com.nh.shopbillmanager.ui.billing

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.nh.shopbillmanager.data.entity.InvoiceStatus
import com.nh.shopbillmanager.data.entity.PaymentMethod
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
fun BillDetailsScreen(
    invoiceId: Long,
    onBack: () -> Unit,
    onEditDraft: (Long) -> Unit,
    onPreviewInvoice: (Long) -> Unit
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
    val data by vm.observeInvoiceWithItems(invoiceId).collectAsStateWithLifecycle(initialValue = null)
    val payments by vm.observeInvoicePayments(invoiceId).collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₹" }
    val scope = rememberCoroutineScope()

    var showPaymentDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showDeleteDraftConfirm by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    val invoice = data?.invoice

    if (showCancelConfirm && invoice != null) {
        ConfirmDialog(
            title = "Cancel Invoice?",
            message = "Cancelling ${invoice.invoiceNumber} will restore all product stock quantities. This cannot be undone.",
            confirmLabel = "Cancel Invoice",
            isDestructive = true,
            onConfirm = {
                showCancelConfirm = false
                scope.launch {
                    vm.cancelInvoice(invoice.id)
                        .onFailure { actionError = it.message }
                }
            },
            onDismiss = { showCancelConfirm = false }
        )
    }

    if (showDeleteDraftConfirm && invoice != null) {
        ConfirmDialog(
            title = "Delete Draft?",
            message = "Delete draft ${invoice.invoiceNumber}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteDraftConfirm = false
                scope.launch {
                    vm.deleteDraft(invoice.id)
                        .onSuccess { onBack() }
                        .onFailure { actionError = it.message }
                }
            },
            onDismiss = { showDeleteDraftConfirm = false }
        )
    }

    if (showPaymentDialog && invoice != null) {
        var amountText by remember { mutableStateOf(MoneyUtils.paiseToPlainRupees(invoice.dueAmountPaise)) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var refText by remember { mutableStateOf("") }
        var notesText by remember { mutableStateOf("") }
        var payErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Record Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Outstanding Due: ${MoneyUtils.formatCurrency(invoice.dueAmountPaise, sym)}",
                        fontWeight = FontWeight.SemiBold
                    )
                    if (payErr != null) Text(payErr!!, color = DangerRed)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; payErr = null },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.all.take(2).forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(PaymentMethod.displayName(m)) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.all.drop(2).forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(PaymentMethod.displayName(m)) }
                            )
                        }
                    }
                    if (method != PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = refText,
                            onValueChange = { refText = it },
                            label = { Text("Reference / UTR") },
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val paise = MoneyUtils.rupeesStringToPaise(amountText)
                    if (paise == null || paise <= 0L) {
                        payErr = "Enter a valid positive amount"
                        return@Button
                    }
                    scope.launch {
                        vm.recordPayment(invoice.id, paise, method, refText, notesText)
                            .onSuccess { showPaymentDialog = false }
                            .onFailure { payErr = it.message }
                    }
                }) { Text("Save Payment") }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = invoice?.invoiceNumber ?: "Bill Details",
                subtitle = invoice?.status,
                onBack = onBack,
                actions = {
                    if (invoice != null) {
                        IconButton(onClick = { onPreviewInvoice(invoice.id) }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF Preview")
                        }
                        if (invoice.status == InvoiceStatus.DRAFT) {
                            IconButton(onClick = { onEditDraft(invoice.id) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Draft")
                            }
                            IconButton(onClick = { showDeleteDraftConfirm = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Draft", tint = DangerRed)
                            }
                        } else if (invoice.status == InvoiceStatus.FINALIZED) {
                            IconButton(onClick = { showCancelConfirm = true }) {
                                Icon(Icons.Default.Cancel, contentDescription = "Cancel Invoice", tint = DangerRed)
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        val d = data
        if (d == null) {
            Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                Text("Invoice not found.")
            }
            return@Scaffold
        }
        val inv = d.invoice

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (actionError != null) {
                item { Text(actionError!!, color = DangerRed) }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(inv.customerName, style = MaterialTheme.typography.titleLarge)
                            StatusBadge(if (inv.status == InvoiceStatus.FINALIZED) inv.paymentStatus else inv.status)
                        }
                        if (inv.customerMobile.isNotBlank()) Text("Mobile: ${inv.customerMobile}")
                        if (inv.customerAddress.isNotBlank()) Text("Address: ${inv.customerAddress}")
                        Text(
                            "Created: ${DateUtils.formatDateTime(inv.createdAt)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text("Items (${d.items.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(d.items, key = { it.id }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${MoneyUtils.formatQuantity(item.quantityMilli)} ${item.unit} × ${MoneyUtils.formatCurrency(item.unitPricePaise, sym)}" +
                                    if (item.discountPaise > 0) " (Disc: ${MoneyUtils.formatCurrency(item.discountPaise, sym)})" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            MoneyUtils.formatCurrency(item.lineTotalPaise, sym),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RowDetail("Subtotal", MoneyUtils.formatCurrency(inv.subtotalPaise, sym))
                        val disc = inv.itemDiscountTotalPaise + inv.overallDiscountPaise
                        if (disc > 0L) RowDetail("Discount", "-${MoneyUtils.formatCurrency(disc, sym)}")
                        if (inv.taxAmountPaise > 0L) RowDetail("Tax (${MoneyUtils.bpsToPercentString(inv.taxRateBps)}%)", MoneyUtils.formatCurrency(inv.taxAmountPaise, sym))
                        HorizontalDivider()
                        RowDetail("Grand Total", MoneyUtils.formatCurrency(inv.grandTotalPaise, sym), bold = true)
                        RowDetail("Paid", MoneyUtils.formatCurrency(inv.paidAmountPaise, sym), valueColor = SuccessGreen)
                        RowDetail(
                            "Due",
                            MoneyUtils.formatCurrency(inv.dueAmountPaise, sym),
                            bold = true,
                            valueColor = if (inv.dueAmountPaise > 0) DangerRed else SuccessGreen
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onPreviewInvoice(inv.id) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF / Print")
                    }
                    if (inv.status == InvoiceStatus.FINALIZED && inv.dueAmountPaise > 0L) {
                        Button(
                            onClick = { showPaymentDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Payment")
                        }
                    }
                }
            }

            if (payments.isNotEmpty()) {
                item {
                    Text("Payment History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(payments, key = { it.id }) { pay ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(PaymentMethod.displayName(pay.method), style = MaterialTheme.typography.titleMedium)
                                if (pay.referenceNumber.isNotBlank()) {
                                    Text("Ref: ${pay.referenceNumber}", style = MaterialTheme.typography.labelMedium)
                                }
                                Text(
                                    DateUtils.formatDateTime(pay.paidAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                MoneyUtils.formatCurrency(pay.amountPaise, sym),
                                style = MaterialTheme.typography.titleMedium,
                                color = SuccessGreen,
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
private fun RowDetail(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = valueColor)
    }
}
