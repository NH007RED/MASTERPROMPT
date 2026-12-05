package com.nh.shopbillmanager.ui.billing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.PaymentMethod
import com.nh.shopbillmanager.domain.model.BillLineDraft
import com.nh.shopbillmanager.domain.usecase.BillingCalculator
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillEditorScreen(
    existingInvoiceId: Long? = null,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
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
    val scope = rememberCoroutineScope()
    val customers by vm.allCustomers.collectAsStateWithLifecycle()
    val products by vm.allProducts.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val sym = settings.currencySymbol.ifBlank { "₹" }

    var invoiceNumber by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    val lines = remember { mutableStateListOf<BillLineDraft>() }
    var overallDiscountText by remember { mutableStateOf("0") }
    var taxEnabled by remember { mutableStateOf(false) }
    var taxRateText by remember { mutableStateOf("18") }
    var amountReceivedText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paymentRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    var showCustomerPicker by remember { mutableStateOf(false) }
    var showQuickAddCustomer by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var editingLine by remember { mutableStateOf<BillLineDraft?>(null) }

    LaunchedEffect(existingInvoiceId) {
        val currentSettings = vm.getSettingsOnce()
        if (existingInvoiceId != null) {
            val data = vm.getInvoiceWithItemsOnce(existingInvoiceId)
            if (data != null) {
                invoiceNumber = data.invoice.invoiceNumber
                selectedCustomer = data.invoice.customerId?.let { cid ->
                    vm.getCustomerOnce(cid)
                }
                lines.clear()
                data.items.forEach { item ->
                    val prod = item.productId?.let { pid -> vm.getProductOnce(pid) }
                    lines.add(
                        BillLineDraft(
                            localKey = UUID.randomUUID().toString(),
                            productId = item.productId,
                            productName = item.productName,
                            productSku = item.productSku,
                            unit = item.unit,
                            purchasePricePaise = item.purchasePricePaise,
                            unitPricePaise = item.unitPricePaise,
                            quantityMilli = item.quantityMilli,
                            discountPaise = item.discountPaise,
                            availableStockMilli = prod?.stockMilli ?: Long.MAX_VALUE
                        )
                    )
                }
                overallDiscountText = MoneyUtils.paiseToPlainRupees(data.invoice.overallDiscountPaise)
                taxEnabled = data.invoice.taxRateBps > 0
                taxRateText = MoneyUtils.bpsToPercentString(
                    data.invoice.taxRateBps.takeIf { it > 0 } ?: currentSettings.defaultTaxRateBps
                )
                notes = data.invoice.notes
            }
        } else {
            invoiceNumber = vm.generateNextInvoiceNumber()
            taxEnabled = currentSettings.defaultTaxEnabled
            taxRateText = MoneyUtils.bpsToPercentString(currentSettings.defaultTaxRateBps)
        }
    }

    val overallDiscountPaise = MoneyUtils.rupeesStringToPaise(overallDiscountText) ?: 0L
    val taxBps = if (taxEnabled) (MoneyUtils.percentStringToBps(taxRateText) ?: 0) else 0
    val receivedPaise = MoneyUtils.rupeesStringToPaise(amountReceivedText) ?: 0L
    val totals = BillingCalculator.calculateTotals(
        lines = lines,
        overallDiscountPaise = overallDiscountPaise,
        taxRateBps = taxBps,
        amountReceivedPaise = receivedPaise
    )

    // Dialogs
    if (showCustomerPicker) {
        var custSearch by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("Select Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = custSearch,
                        onValueChange = { custSearch = it },
                        placeholder = { Text("Search customer...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(onClick = {
                        selectedCustomer = null
                        showCustomerPicker = false
                    }) { Text("Walk-in Customer (No selection)") }

                    val filtered = customers.filter {
                        custSearch.isBlank() ||
                            it.name.contains(custSearch, ignoreCase = true) ||
                            it.mobile.contains(custSearch, ignoreCase = true)
                    }
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(filtered, key = { it.id }) { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedCustomer = c
                                        showCustomerPicker = false
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(c.name, fontWeight = FontWeight.SemiBold)
                                Text(c.mobile, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCustomerPicker = false
                    showQuickAddCustomer = true
                }) { Text("+ New Customer") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("Close") }
            }
        )
    }

    if (showQuickAddCustomer) {
        var cName by remember { mutableStateOf("") }
        var cMobile by remember { mutableStateOf("") }
        var cAddr by remember { mutableStateOf("") }
        var cErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showQuickAddCustomer = false },
            title = { Text("Quick Add Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (cErr != null) Text(cErr!!, color = DangerRed)
                    OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Name *") }, singleLine = true)
                    OutlinedTextField(value = cMobile, onValueChange = { cMobile = it }, label = { Text("Mobile *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(value = cAddr, onValueChange = { cAddr = it }, label = { Text("Address") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        vm.quickAddCustomer(cName, cMobile, cAddr)
                            .onSuccess {
                                selectedCustomer = it
                                showQuickAddCustomer = false
                            }
                            .onFailure { cErr = it.message }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddCustomer = false }) { Text("Cancel") }
            }
        )
    }

    if (showProductPicker) {
        var prodSearch by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showProductPicker = false },
            title = { Text("Add Product to Bill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prodSearch,
                        onValueChange = { prodSearch = it },
                        placeholder = { Text("Search product or SKU...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val filtered = products.filter {
                        prodSearch.isBlank() ||
                            it.name.contains(prodSearch, ignoreCase = true) ||
                            it.sku.contains(prodSearch, ignoreCase = true)
                    }
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(filtered, key = { it.id }) { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val existingIdx = lines.indexOfFirst { it.productId == p.id }
                                        if (existingIdx >= 0) {
                                            val cur = lines[existingIdx]
                                            lines[existingIdx] = cur.copy(quantityMilli = cur.quantityMilli + 1000L)
                                        } else {
                                            lines.add(
                                                BillLineDraft(
                                                    localKey = UUID.randomUUID().toString(),
                                                    productId = p.id,
                                                    productName = p.name,
                                                    productSku = p.sku,
                                                    unit = p.unit,
                                                    purchasePricePaise = p.purchasePricePaise,
                                                    unitPricePaise = p.sellingPricePaise,
                                                    quantityMilli = 1000L,
                                                    discountPaise = 0L,
                                                    availableStockMilli = p.stockMilli
                                                )
                                            )
                                        }
                                        showProductPicker = false
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Stock: ${MoneyUtils.formatQuantity(p.stockMilli)} ${p.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (p.stockMilli <= 0L) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(MoneyUtils.formatCurrency(p.sellingPricePaise, sym), fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProductPicker = false }) { Text("Done") }
            }
        )
    }

    editingLine?.let { target ->
        var qtyText by remember(target.localKey) { mutableStateOf(MoneyUtils.formatQuantity(target.quantityMilli)) }
        var priceText by remember(target.localKey) { mutableStateOf(MoneyUtils.paiseToPlainRupees(target.unitPricePaise)) }
        var discText by remember(target.localKey) { mutableStateOf(MoneyUtils.paiseToPlainRupees(target.discountPaise)) }
        var lineErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingLine = null },
            title = { Text("Edit ${target.productName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (lineErr != null) Text(lineErr!!, color = DangerRed)
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; lineErr = null },
                        label = { Text("Quantity (${target.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; lineErr = null },
                        enabled = settings.allowPriceEditDuringBilling,
                        label = {
                            Text(
                                if (settings.allowPriceEditDuringBilling) "Selling Price (₹)"
                                else "Selling Price (Locked in Settings)"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = discText,
                        onValueChange = { discText = it; lineErr = null },
                        label = { Text("Item Discount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val q = MoneyUtils.quantityStringToMilli(qtyText)
                    val p = MoneyUtils.rupeesStringToPaise(priceText)
                    val d = MoneyUtils.rupeesStringToPaise(discText)
                    if (q == null || q <= 0L) {
                        lineErr = "Enter valid positive quantity"
                        return@Button
                    }
                    if (p == null) {
                        lineErr = "Enter valid unit price"
                        return@Button
                    }
                    if (d == null) {
                        lineErr = "Enter valid discount"
                        return@Button
                    }
                    val idx = lines.indexOfFirst { it.localKey == target.localKey }
                    if (idx >= 0) {
                        lines[idx] = target.copy(quantityMilli = q, unitPricePaise = p, discountPaise = d)
                    }
                    editingLine = null
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { editingLine = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = if (existingInvoiceId != null) "Edit Draft Bill" else "Create Bill",
                subtitle = invoiceNumber,
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorMsg != null) {
                item {
                    Text(errorMsg!!, color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            }

            // Invoice Number & Customer
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = invoiceNumber,
                            onValueChange = { invoiceNumber = it },
                            label = { Text("Invoice Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Customer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    selectedCustomer?.let { "${it.name} (${it.mobile})" } ?: "Walk-in Customer",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Row {
                                IconButton(onClick = { showQuickAddCustomer = true }) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Customer")
                                }
                                OutlinedButton(onClick = { showCustomerPicker = true }) {
                                    Text("Select")
                                }
                            }
                        }
                    }
                }
            }

            // Items Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bill Items (${lines.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(onClick = { showProductPicker = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Product")
                    }
                }
            }

            items(lines, key = { it.localKey }) { line ->
                val calc = BillingCalculator.calculateLine(line)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingLine = line },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.productName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${MoneyUtils.formatQuantity(line.quantityMilli)} ${line.unit} × ${MoneyUtils.formatCurrency(line.unitPricePaise, sym)}" +
                                    if (line.discountPaise > 0) " (-${MoneyUtils.formatCurrency(line.discountPaise, sym)})" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Tap to edit qty/price/discount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                MoneyUtils.formatCurrency(calc.lineTotalPaise, sym),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { lines.removeAll { it.localKey == line.localKey } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = DangerRed)
                            }
                        }
                    }
                }
            }

            // Discounts, Tax & Payment
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = overallDiscountText,
                            onValueChange = { overallDiscountText = it },
                            label = { Text("Overall Discount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Apply Tax (GST)", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = taxEnabled, onCheckedChange = { taxEnabled = it })
                        }
                        if (taxEnabled) {
                            OutlinedTextField(
                                value = taxRateText,
                                onValueChange = { taxRateText = it },
                                label = { Text("Tax Rate (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        HorizontalDivider()
                        SummaryRow("Subtotal", MoneyUtils.formatCurrency(totals.subtotalPaise, sym))
                        val totalDisc = totals.itemDiscountTotalPaise + totals.overallDiscountPaise
                        if (totalDisc > 0L) {
                            SummaryRow("Total Discount", "-${MoneyUtils.formatCurrency(totalDisc, sym)}")
                        }
                        if (totals.taxAmountPaise > 0L) {
                            SummaryRow("Tax (${MoneyUtils.bpsToPercentString(totals.taxRateBps)}%)", MoneyUtils.formatCurrency(totals.taxAmountPaise, sym))
                        }
                        SummaryRow("Grand Total", MoneyUtils.formatCurrency(totals.grandTotalPaise, sym), bold = true)

                        OutlinedTextField(
                            value = amountReceivedText,
                            onValueChange = { amountReceivedText = it },
                            label = { Text("Amount Received (₹)") },
                            placeholder = { Text("0.00 (leave blank for full due)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            trailingIcon = {
                                TextButton(onClick = {
                                    amountReceivedText = MoneyUtils.paiseToPlainRupees(totals.grandTotalPaise)
                                }) { Text("Full") }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SummaryRow("Due Amount", MoneyUtils.formatCurrency(totals.dueAmountPaise, sym), bold = true)

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            PaymentMethod.all.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(PaymentMethod.displayName(method)) }
                                )
                            }
                        }
                        if (paymentMethod != PaymentMethod.CASH) {
                            OutlinedTextField(
                                value = paymentRef,
                                onValueChange = { paymentRef = it },
                                label = { Text("Transaction / UPI Reference") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Bill Notes (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            saving = true
                            errorMsg = null
                            scope.launch {
                                vm.saveBill(
                                    existingInvoiceId = existingInvoiceId,
                                    invoiceNumber = invoiceNumber,
                                    customer = selectedCustomer,
                                    lines = lines.toList(),
                                    overallDiscountPaise = overallDiscountPaise,
                                    taxRateBps = taxBps,
                                    amountReceivedPaise = receivedPaise,
                                    paymentMethod = paymentMethod,
                                    paymentReference = paymentRef,
                                    notes = notes,
                                    finalize = false
                                ).onSuccess { id ->
                                    saving = false
                                    onSaved(id)
                                }.onFailure {
                                    saving = false
                                    errorMsg = it.message
                                }
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Draft") }

                    Button(
                        onClick = {
                            saving = true
                            errorMsg = null
                            scope.launch {
                                vm.saveBill(
                                    existingInvoiceId = existingInvoiceId,
                                    invoiceNumber = invoiceNumber,
                                    customer = selectedCustomer,
                                    lines = lines.toList(),
                                    overallDiscountPaise = overallDiscountPaise,
                                    taxRateBps = taxBps,
                                    amountReceivedPaise = receivedPaise,
                                    paymentMethod = paymentMethod,
                                    paymentReference = paymentRef,
                                    notes = notes,
                                    finalize = true
                                ).onSuccess { id ->
                                    saving = false
                                    onSaved(id)
                                }.onFailure {
                                    saving = false
                                    errorMsg = it.message
                                }
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.weight(1f)
                    ) { Text("Finalize Bill") }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
