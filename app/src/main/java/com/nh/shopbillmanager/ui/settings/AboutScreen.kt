package com.nh.shopbillmanager.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nh.shopbillmanager.BuildConfig
import com.nh.shopbillmanager.ui.components.ShopTopBar

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    Scaffold(
        topBar = { ShopTopBar(title = "About Application", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("NH Shop Bill Manager", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "A 100% offline billing, inventory, customer ledger, payment tracking, PDF invoicing, and sales reporting solution built for small shops, retail stores, and wholesalers.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Data & Privacy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("• Zero internet permission required", style = MaterialTheme.typography.bodyMedium)
                    Text("• No cloud, no Firebase, no external APIs", style = MaterialTheme.typography.bodyMedium)
                    Text("• All data stored locally in SQLite (Room)", style = MaterialTheme.typography.bodyMedium)
                    Text("• Exact BigDecimal financial calculations", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
