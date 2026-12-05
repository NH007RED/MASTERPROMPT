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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.PaymentMethod
import com.nh.shopbillmanager.ui.components.EmptyStateView
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils

@Composable
fun PaymentHistoryScreen(
    onBack: () -> Unit,
    onOpenBill: (Long) -> Unit
) {
    val vm = shopViewModel {
        PaymentViewModel(it.invoiceRepository, it.paymentRepository, it.settingsRepository)
    }
    val payments by vm.allPayments.collectAsStateWithLifecycle()
    val sym by vm.currencySymbol.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            ShopTopBar(
                title = "Payment History",
                subtitle = "${payments.size} transactions",
                onBack = onBack
            )
        }
    ) { padding ->
        if (payments.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.Payments,
                title = "No payments recorded",
                subtitle = "Payments recorded during billing or later collections appear here.",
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
                items(payments, key = { it.id }) { p ->
                    Card(
                        onClick = { onOpenBill(p.invoiceId) },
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
                                Text("${p.invoiceNumber} • ${p.customerName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${PaymentMethod.displayName(p.method)}" +
                                        if (p.referenceNumber.isNotBlank()) " • Ref: ${p.referenceNumber}" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    DateUtils.formatDateTime(p.paidAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                MoneyUtils.formatCurrency(p.amountPaise, sym),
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
