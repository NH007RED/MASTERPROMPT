package com.nh.shopbillmanager.ui.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    productId: Long? = null,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val vm = shopViewModel { ProductViewModel(it.productRepository, it.settingsRepository) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val isEdit = productId != null

    var existing by remember { mutableStateOf<ProductEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedCategoryName by remember { mutableStateOf("General") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var purchasePrice by remember { mutableStateOf("") }
    var sellingPrice by remember { mutableStateOf("") }
    var stockQty by remember { mutableStateOf("") }
    var lowStockThreshold by remember { mutableStateOf("5") }
    var unit by remember { mutableStateOf("pcs") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(productId) {
        if (productId != null) {
            vm.getProductOnce(productId)?.let { p ->
                existing = p
                name = p.name
                sku = p.sku
                selectedCategoryId = p.categoryId
                selectedCategoryName = p.categoryName
                purchasePrice = MoneyUtils.paiseToPlainRupees(p.purchasePricePaise)
                sellingPrice = MoneyUtils.paiseToPlainRupees(p.sellingPricePaise)
                stockQty = MoneyUtils.formatQuantity(p.stockMilli)
                lowStockThreshold = MoneyUtils.formatQuantity(p.lowStockThresholdMilli)
                unit = p.unit
            }
        }
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = if (isEdit) "Edit Product" else "Add Product",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorMessage != null) {
                Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMessage = null },
                label = { Text("Product Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sku,
                onValueChange = { sku = it },
                label = { Text("SKU / Barcode (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCategoryName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            onClick = {
                                selectedCategoryId = cat.id
                                selectedCategoryName = cat.name
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it; errorMessage = null },
                    label = { Text("Purchase Price (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sellingPrice,
                    onValueChange = { sellingPrice = it; errorMessage = null },
                    label = { Text("Selling Price (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = stockQty,
                    onValueChange = { stockQty = it; errorMessage = null },
                    label = { Text("Stock Qty *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (pcs/kg/L)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = lowStockThreshold,
                onValueChange = { lowStockThreshold = it },
                label = { Text("Low Stock Warning Threshold") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val pp = MoneyUtils.rupeesStringToPaise(purchasePrice)
                    val sp = MoneyUtils.rupeesStringToPaise(sellingPrice)
                    val sq = MoneyUtils.quantityStringToMilli(stockQty)
                    val low = MoneyUtils.quantityStringToMilli(lowStockThreshold) ?: 5000L

                    if (name.trim().isEmpty()) {
                        errorMessage = "Product name is required"
                        return@Button
                    }
                    if (purchasePrice.isBlank() || sellingPrice.isBlank() || pp == null || sp == null) {
                        errorMessage = "Enter valid purchase and selling prices"
                        return@Button
                    }
                    if (sq == null) {
                        errorMessage = "Enter valid stock quantity"
                        return@Button
                    }

                    saving = true
                    scope.launch {
                        val res = if (isEdit && existing != null) {
                            vm.updateProduct(
                                existing!!.copy(
                                    name = name,
                                    sku = sku,
                                    categoryId = selectedCategoryId,
                                    categoryName = selectedCategoryName,
                                    purchasePricePaise = pp,
                                    sellingPricePaise = sp,
                                    stockMilli = sq,
                                    lowStockThresholdMilli = low,
                                    unit = unit
                                )
                            ).map { existing!!.id }
                        } else {
                            vm.addProduct(
                                name = name,
                                sku = sku,
                                categoryId = selectedCategoryId,
                                categoryName = selectedCategoryName,
                                purchasePricePaise = pp,
                                sellingPricePaise = sp,
                                stockMilli = sq,
                                lowStockThresholdMilli = low,
                                unit = unit
                            )
                        }
                        saving = false
                        res.onSuccess { onSaved(it) }
                            .onFailure { errorMessage = it.message ?: "Failed to save product" }
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEdit) "Update Product" else "Save Product")
            }
        }
    }
}
