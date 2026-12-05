package com.nh.shopbillmanager.ui.customers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import kotlinx.coroutines.launch

@Composable
fun CustomerFormScreen(
    customerId: Long? = null,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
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
    val isEdit = customerId != null

    var existing by remember { mutableStateOf<CustomerEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(customerId) {
        if (customerId != null) {
            vm.getCustomerOnce(customerId)?.let { c ->
                existing = c
                name = c.name
                mobile = c.mobile
                address = c.address
                email = c.email
            }
        }
    }

    Scaffold(
        topBar = {
            ShopTopBar(
                title = if (isEdit) "Edit Customer" else "Add Customer",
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
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMessage = null },
                label = { Text("Customer Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it; errorMessage = null },
                label = { Text("Mobile Number *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email (Optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    saving = true
                    errorMessage = null
                    scope.launch {
                        val result = if (isEdit && existing != null) {
                            vm.updateCustomer(
                                existing!!.copy(
                                    name = name,
                                    mobile = mobile,
                                    address = address,
                                    email = email
                                )
                            ).map { existing!!.id }
                        } else {
                            vm.addCustomer(name, mobile, address, email)
                        }
                        saving = false
                        result.onSuccess { id -> onSaved(id) }
                            .onFailure { errorMessage = it.message ?: "Failed to save customer" }
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEdit) "Update Customer" else "Save Customer")
            }
        }
    }
}
