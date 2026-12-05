package com.nh.shopbillmanager.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.data.dao.CustomerSummaryRow
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.repository.CustomerRepository
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.PaymentRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class CustomerViewModel(
    private val customerRepository: CustomerRepository,
    private val invoiceRepository: InvoiceRepository,
    private val paymentRepository: PaymentRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val searchQuery = MutableStateFlow("")

    val currencySymbol: StateFlow<String> = settingsRepository.observeSettings()
        .map { it.currencySymbol.ifBlank { "₹" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "₹")

    val customers: StateFlow<List<CustomerSummaryRow>> = combine(
        customerRepository.observeSummaries(),
        searchQuery
    ) { list, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) list
        else list.filter {
            it.name.lowercase().contains(q) ||
                it.mobile.lowercase().contains(q) ||
                it.address.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeCustomer(id: Long): Flow<CustomerEntity?> = customerRepository.observeById(id)

    fun observeCustomerInvoices(id: Long): Flow<List<InvoiceEntity>> =
        invoiceRepository.observeByCustomer(id)

    fun observeCustomerPayments(id: Long): Flow<List<PaymentEntity>> =
        paymentRepository.observePaymentsForCustomer(id)

    suspend fun getCustomerOnce(id: Long): CustomerEntity? = customerRepository.getById(id)

    suspend fun addCustomer(name: String, mobile: String, address: String, email: String): Result<Long> =
        customerRepository.addCustomer(name, mobile, address, email)

    suspend fun updateCustomer(customer: CustomerEntity): Result<Unit> =
        customerRepository.updateCustomer(customer)

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> =
        customerRepository.deleteCustomer(customer)
}
