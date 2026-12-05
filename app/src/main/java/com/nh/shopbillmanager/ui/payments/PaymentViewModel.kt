package com.nh.shopbillmanager.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.PaymentRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class PaymentViewModel(
    private val invoiceRepository: InvoiceRepository,
    private val paymentRepository: PaymentRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val currencySymbol: StateFlow<String> = settingsRepository.observeSettings()
        .map { it.currencySymbol.ifBlank { "₹" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "₹")

    val dueInvoices: StateFlow<List<InvoiceEntity>> = invoiceRepository.observeDueInvoices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<PaymentEntity>> = paymentRepository.observeAllPayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun recordPayment(
        invoiceId: Long,
        amountPaise: Long,
        method: String,
        referenceNumber: String,
        notes: String
    ): Result<Long> = paymentRepository.recordPayment(invoiceId, amountPaise, method, referenceNumber, notes)
}
