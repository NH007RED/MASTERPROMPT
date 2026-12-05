package com.nh.shopbillmanager.ui.settings

import android.widget.Toast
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.ReceiptFormat
import com.nh.shopbillmanager.ui.components.ShopTopBar
import com.nh.shopbillmanager.ui.shopViewModel
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@Composable
fun InvoiceSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vm = shopViewModel { SettingsViewModel(it.settingsRepository, it.backupManager) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var prefix by remember { mutableStateOf("INV") }
    var nextSeq by remember { mutableStateOf("1") }
    var footer by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("₹") }
    var taxEnabled by remember { mutableStateOf(false) }
    var taxRate by remember { mutableStateOf("18") }
    var receiptFormat by remember { mutableStateOf(ReceiptFormat.A4) }
    var allowPriceEdit by remember { mutableStateOf(true) }

    LaunchedEffect(settings) {
        prefix = settings.invoicePrefix
        nextSeq = settings.nextInvoiceSequence.toString()
        footer = settings.invoiceFooter
        currency = settings.currencySymbol
        taxEnabled = settings.defaultTaxEnabled
        taxRate = MoneyUtils.bpsToPercentString(settings.defaultTaxRateBps)
        receiptFormat = settings.defaultReceiptFormat
        allowPriceEdit = settings.allowPriceEditDuringBilling
    }

    Scaffold(
        topBar = { ShopTopBar(title = "Invoice Settings", onBack = onBack) }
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
            OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("Invoice Prefix *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = nextSeq, onValueChange = { nextSeq = it }, label = { Text("Next Invoice Sequence") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency Symbol") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Invoice Footer Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Tax by Default")
                Switch(checked = taxEnabled, onCheckedChange = { taxEnabled = it })
            }

            OutlinedTextField(
                value = taxRate,
                onValueChange = { taxRate = it },
                label = { Text("Default Tax Rate (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Allow Price Edit During Billing")
                Switch(checked = allowPriceEdit, onCheckedChange = { allowPriceEdit = it })
            }

            Text("Default Receipt / Print Format", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = receiptFormat == ReceiptFormat.A4, onClick = { receiptFormat = ReceiptFormat.A4 }, label = { Text("A4") })
                FilterChip(selected = receiptFormat == ReceiptFormat.THERMAL_58, onClick = { receiptFormat = ReceiptFormat.THERMAL_58 }, label = { Text("58mm") })
                FilterChip(selected = receiptFormat == ReceiptFormat.THERMAL_80, onClick = { receiptFormat = ReceiptFormat.THERMAL_80 }, label = { Text("80mm") })
            }

            Button(
                onClick = {
                    val seq = nextSeq.toLongOrNull()?.coerceAtLeast(1L) ?: settings.nextInvoiceSequence
                    val bps = MoneyUtils.percentStringToBps(taxRate) ?: settings.defaultTaxRateBps
                    scope.launch {
                        vm.saveSettings(
                            settings.copy(
                                invoicePrefix = prefix,
                                nextInvoiceSequence = seq,
                                invoiceFooter = footer,
                                currencySymbol = currency.ifBlank { "₹" },
                                defaultTaxEnabled = taxEnabled,
                                defaultTaxRateBps = bps,
                                defaultReceiptFormat = receiptFormat,
                                allowPriceEditDuringBilling = allowPriceEdit
                            )
                        ).onSuccess {
                            Toast.makeText(context, "Invoice settings saved", Toast.LENGTH_SHORT).show()
                            onBack()
                        }.onFailure {
                            Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Invoice Settings") }
        }
    }
}
