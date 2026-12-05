package com.nh.shopbillmanager.ui.settings

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nh.shopbillmanager.ui.components.ShopTopBar

private data class MoreMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun MoreScreen(
    onOpenPayments: () -> Unit,
    onOpenPaymentHistory: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenShopSettings: () -> Unit,
    onOpenInvoiceSettings: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val menuItems = listOf(
        MoreMenuItem("Payment Management", "Collect pending & partial dues", Icons.Default.Payment, onOpenPayments),
        MoreMenuItem("Payment History", "All recorded transactions", Icons.Default.History, onOpenPaymentHistory),
        MoreMenuItem("Sales Reports", "Daily, weekly, monthly, custom PDF", Icons.Default.Assessment, onOpenReports),
        MoreMenuItem("Category Management", "Organize product categories", Icons.Default.Category, onOpenCategories),
        MoreMenuItem("Shop Settings", "Shop name, address, GSTIN, logo", Icons.Default.Store, onOpenShopSettings),
        MoreMenuItem("Invoice Settings", "Prefix, tax, footer, receipt size", Icons.Default.Receipt, onOpenInvoiceSettings),
        MoreMenuItem("Backup & Restore", "100% offline JSON export & import", Icons.Default.Backup, onOpenBackupRestore),
        MoreMenuItem("App Settings", "Light / Dark theme appearance", Icons.Default.DarkMode, onOpenAppSettings),
        MoreMenuItem("About Application", "NH Shop Bill Manager v1.0", Icons.Default.Info, onOpenAbout)
    )

    Scaffold(
        topBar = {
            ShopTopBar(title = "More", subtitle = "Reports, Payments & Settings")
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(menuItems) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = item.onClick),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
