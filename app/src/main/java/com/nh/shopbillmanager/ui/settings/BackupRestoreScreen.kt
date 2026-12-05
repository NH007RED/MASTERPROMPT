package com.nh.shopbillmanager.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nh.shopbillmanager.backup.BackupSummary
import com.nh.shopbillmanager.ui.components.ConfirmDialog
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.ui.theme.DangerRed
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import kotlinx.coroutines.launch

@Composable
fun BackupRestoreScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vm = shopViewModel { SettingsViewModel(it.settingsRepository, it.backupManager) }
    val scope = rememberCoroutineScope()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var pendingRestoreSummary by remember { mutableStateOf<BackupSummary?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val out = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open destination file")
                    out.use { stream ->
                        vm.exportBackup(stream)
                            .onSuccess { s ->
                                isError = false
                                statusMessage = "Backup exported: ${s.customerCount} customers, ${s.productCount} products, ${s.invoiceCount} bills."
                            }
                            .onFailure { e ->
                                isError = true
                                statusMessage = "Export failed: ${e.message}"
                            }
                    }
                } catch (e: Exception) {
                    isError = true
                    statusMessage = "Export failed: ${e.message}"
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Unable to open backup file")
                val (raw, validation) = input.use { vm.readAndValidateBackup(it) }
                validation.onSuccess { summary ->
                    pendingRestoreJson = raw
                    pendingRestoreSummary = summary
                    isError = false
                }.onFailure { e ->
                    isError = true
                    statusMessage = "Invalid backup file: ${e.message}"
                }
            } catch (e: Exception) {
                isError = true
                statusMessage = "Could not read file: ${e.message}"
            }
        }
    }

    if (pendingRestoreJson != null && pendingRestoreSummary != null) {
        val s = pendingRestoreSummary!!
        ConfirmDialog(
            title = "Replace Existing Data?",
            message = "This backup (${DateUtils.formatDateTime(s.exportedAt)}) contains ${s.customerCount} customers, ${s.productCount} products, ${s.invoiceCount} bills, and ${s.paymentCount} payments. Restoring will replace all current data on this device.",
            confirmLabel = "Restore Now",
            isDestructive = true,
            onConfirm = {
                val json = pendingRestoreJson!!
                pendingRestoreJson = null
                pendingRestoreSummary = null
                scope.launch {
                    vm.restoreBackup(json)
                        .onSuccess {
                            isError = false
                            statusMessage = "Database restored successfully (${it.invoiceCount} bills)."
                            Toast.makeText(context, "Restore completed", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { e ->
                            isError = true
                            statusMessage = "Restore failed: ${e.message}"
                        }
                }
            },
            onDismiss = {
                pendingRestoreJson = null
                pendingRestoreSummary = null
            }
        )
    }

    Scaffold(
        topBar = { ShopTopBar(title = "Backup & Restore", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("100% Offline Local Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Export all customers, products, categories, bills, payments, stock history, and shop settings to a single JSON file on your device storage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    exportLauncher.launch("NHShopBackup_${System.currentTimeMillis()}.json")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Backup File")
            }

            OutlinedButton(
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "*/*"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Upload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import & Restore Backup")
            }

            if (statusMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        text = statusMessage!!,
                        color = if (isError) DangerRed else SuccessGreen,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
