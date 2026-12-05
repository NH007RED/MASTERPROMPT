package com.nh.shopbillmanager.ui.products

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.ui.components.ConfirmDialog
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@Composable
fun ProductDetailsScreen(
    productId: Long,
    onBack: () -> Unit,
    onEditProduct: (Long) -> Unit
) {
    val vm = shopViewModel { ProductViewModel(it.productRepository, it.settingsRepository) }
    val product by vm.observeProduct(productId).collectAsStateWithLifecycle(initialValue = null)
    val movements by vm.observeStockMovements(productId).collectAsStateWithLifecycle(initialValue = emptyList())
    val sym by vm.currencySymbol.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showStockDialog by remember { mutableStateOf(false) }
    var isAddingStock by remember { mutableStateOf(true) }
    var adjustQtyText by remember { mutableStateOf("") }
    var adjustNotes by remember { mutableStateOf("") }
    var adjustError by remember { mutableStateOf<String?>(null) }

    if (showDeleteConfirm && product != null) {
        ConfirmDialog(
            title = "Delete Product?",
            message = "Delete ${product!!.name}? Existing invoices keep historical product snapshots.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                scope.launch {
                    vm.deleteProduct(product!!).onSuccess { onBack() }
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showStockDialog && product != null) {
        AlertDialog(
            onDismissRequest = { showStockDialog = false },
            title = { Text(if (isAddingStock) "Add Stock" else "Reduce Stock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (adjustError != null) {
                        Text(adjustError!!, color = DangerRed)
                    }
                    OutlinedTextField(
                        value = adjustQtyText,
                        onValueChange = { adjustQtyText = it; adjustError = null },
                        label = { Text("Quantity (${product!!.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = adjustNotes,
                        onValueChange = { adjustNotes = it },
                        label = { Text("Reason / Notes") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val milli = MoneyUtils.quantityStringToMilli(adjustQtyText)
                    if (milli == null || milli <= 0L) {
                        adjustError = "Enter a valid positive quantity"
                        return@Button
                    }
                    val delta = if (isAddingStock) milli else -milli
                    scope.launch {
                        vm.adjustStock(productId, delta, adjustNotes)
                            .onSuccess {
                                showStockDialog = false
                                adjustQtyText = ""
                                adjustNotes = ""
                            }
                            .onFailure { adjustError = it.message }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showStockDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = product?.name ?: "Product Details",
                onBack = onBack,
                actions = {
                    if (product != null) {
                        IconButton(onClick = { onEditProduct(productId) }) {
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
        val p = product
        if (p == null) {
            Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                Text("Product not found.")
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge)
                        Text("Category: ${p.categoryName}", style = MaterialTheme.typography.bodyMedium)
                        if (p.sku.isNotBlank()) Text("SKU: ${p.sku}", style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Purchase: ${MoneyUtils.formatCurrency(p.purchasePricePaise, sym)}")
                            Text("Selling: ${MoneyUtils.formatCurrency(p.sellingPricePaise, sym)}", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Current Stock: ${MoneyUtils.formatQuantity(p.stockMilli)} ${p.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (p.stockMilli <= p.lowStockThresholdMilli) DangerRed else SuccessGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { isAddingStock = true; showStockDialog = true },
                                modifier = Modifier.weight(1f)
                            ) { Text("+ Add Stock") }
                            OutlinedButton(
                                onClick = { isAddingStock = false; showStockDialog = true },
                                modifier = Modifier.weight(1f)
                            ) { Text("- Reduce Stock") }
                        }
                    }
                }
            }

            item {
                Text("Stock Movement History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(movements, key = { it.id }) { m ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.reason.replace("_", " "), style = MaterialTheme.typography.labelLarge)
                            if (m.notes.isNotBlank()) {
                                Text(m.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(DateUtils.formatDateTime(m.createdAt), style = MaterialTheme.typography.labelSmall)
                        }
                        val sign = if (m.deltaMilli >= 0) "+" else ""
                        Text(
                            text = "$sign${MoneyUtils.formatQuantity(m.deltaMilli)} ${p.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (m.deltaMilli >= 0) SuccessGreen else DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
