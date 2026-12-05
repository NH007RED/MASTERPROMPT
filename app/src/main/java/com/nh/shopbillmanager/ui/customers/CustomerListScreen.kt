package com.nh.shopbillmanager.ui.customers

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.nh.shopbillmanager.ui.components.EmptyStateView
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.MoneyUtils

@Composable
fun CustomerListScreen(
    onAddCustomer: () -> Unit,
    onCustomerClick: (Long) -> Unit
) {
    val vm = shopViewModel {
        CustomerViewModel(
            it.customerRepository,
            it.invoiceRepository,
            it.paymentRepository,
            it.settingsRepository
        )
    }
    val customers by vm.customers.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val sym by vm.currencySymbol.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            ShopTopBar(
                title = "Customers",
                subtitle = "${customers.size} registered"
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddCustomer) {
                Icon(Icons.Default.Add, contentDescription = "Add Customer")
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
                placeholder = { Text("Search by name, mobile, or address") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (customers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.People,
                    title = if (query.isBlank()) "No customers yet" else "No matching customers",
                    subtitle = "Add your regular customers to track purchases and dues.",
                    action = {
                        Button(onClick = onAddCustomer) { Text("Add Customer") }
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(customers, key = { it.id }) { cust ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCustomerClick(cust.id) },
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
                                    Text(cust.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        cust.mobile,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (cust.address.isNotBlank()) {
                                        Text(
                                            cust.address,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = MoneyUtils.formatCurrency(cust.totalPurchasePaise, sym),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (cust.totalDuePaise > 0L)
                                            "Due: ${MoneyUtils.formatCurrency(cust.totalDuePaise, sym)}"
                                        else "Settled",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (cust.totalDuePaise > 0L) DangerRed else SuccessGreen,
                                        fontWeight = FontWeight.SemiBold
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
