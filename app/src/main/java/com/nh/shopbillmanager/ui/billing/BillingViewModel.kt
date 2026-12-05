package com.nh.shopbillmanager.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.data.dao.InvoiceWithItems
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.repository.CustomerRepository
import com.nh.shopbillmanager.data.repository.DraftItemInput
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.PaymentRepository
import com.nh.shopbillmanager.data.repository.ProductRepository
import com.nh.shopbillmanager.data.repository.SaveInvoiceRequest
import com.nh.shopbillmanager.data.repository.SettingsRepository
import com.nh.shopbillmanager.domain.model.BillLineDraft
import com.nh.shopbillmanager.domain.usecase.BillingCalculator
import com.nh.shopbillmanager.domain.usecase.ValidateInvoiceUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class BillingViewModel(
    private val invoiceRepository: InvoiceRepository,
    private val customerRepository: CustomerRepository,
    private val productRepository: ProductRepository,
    private val paymentRepository: PaymentRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val validator = ValidateInvoiceUseCase()

    val searchQuery = MutableStateFlow("")
    val statusFilter = MutableStateFlow("ALL") // ALL, FINALIZED, DRAFT, DUE, CANCELLED

    val settings: StateFlow<ShopSettingsEntity> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    val allCustomers: StateFlow<List<CustomerEntity>> = customerRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<ProductEntity>> = productRepository.observeAllProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredInvoices: StateFlow<List<InvoiceEntity>> = combine(
        invoiceRepository.observeAll(),
        searchQuery,
        statusFilter
    ) { list, query, filter ->
        val q = query.trim().lowercase()
        list.filter { inv ->
            val matchesFilter = when (filter) {
                "FINALIZED" -> inv.status == "FINALIZED"
                "DRAFT" -> inv.status == "DRAFT"
                "CANCELLED" -> inv.status == "CANCELLED"
                "DUE" -> inv.status == "FINALIZED" && inv.dueAmountPaise > 0L
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.customerName.lowercase().contains(q) ||
                inv.customerMobile.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeInvoiceWithItems(invoiceId: Long): Flow<InvoiceWithItems?> =
        invoiceRepository.observeWithItems(invoiceId)

    fun observeInvoicePayments(invoiceId: Long): Flow<List<PaymentEntity>> =
        paymentRepository.observePaymentsForInvoice(invoiceId)

    suspend fun getInvoiceWithItemsOnce(invoiceId: Long): InvoiceWithItems? =
        invoiceRepository.getWithItems(invoiceId)

    suspend fun getCustomerOnce(customerId: Long): CustomerEntity? =
        customerRepository.getById(customerId)

    suspend fun getProductOnce(productId: Long): ProductEntity? =
        productRepository.getProductById(productId)

    suspend fun getSettingsOnce(): ShopSettingsEntity =
        settingsRepository.getSettingsOnce()

    suspend fun generateNextInvoiceNumber(): String =
        invoiceRepository.generateNextInvoiceNumber()

    suspend fun quickAddCustomer(name: String, mobile: String, address: String): Result<CustomerEntity> {
        return customerRepository.addCustomer(name, mobile, address, "").mapCatching { newId ->
            customerRepository.getById(newId)
                ?: throw IllegalStateException("Customer created but could not be loaded")
        }
    }

    suspend fun saveBill(
        existingInvoiceId: Long?,
        invoiceNumber: String,
        customer: CustomerEntity?,
        lines: List<BillLineDraft>,
        overallDiscountPaise: Long,
        taxRateBps: Int,
        amountReceivedPaise: Long,
        paymentMethod: String,
        paymentReference: String,
        notes: String,
        finalize: Boolean
    ): Result<Long> {
        val totals = BillingCalculator.calculateTotals(
            lines = lines,
            overallDiscountPaise = overallDiscountPaise,
            taxRateBps = taxRateBps,
            amountReceivedPaise = amountReceivedPaise
        )
        val validationError = validator(
            invoiceNumber = invoiceNumber,
            lines = lines,
            totals = totals,
            amountReceivedPaise = amountReceivedPaise,
            isFinalizing = finalize
        )
        if (validationError != null) {
            return Result.failure(IllegalArgumentException(validationError))
        }

        val itemInputs = lines.map { line ->
            val calc = BillingCalculator.calculateLine(line)
            DraftItemInput(
                productId = line.productId,
                productName = line.productName,
                productSku = line.productSku,
                unit = line.unit,
                purchasePricePaise = line.purchasePricePaise,
                unitPricePaise = line.unitPricePaise,
                quantityMilli = line.quantityMilli,
                discountPaise = calc.lineDiscountPaise,
                lineTotalPaise = calc.lineTotalPaise,
                lineProfitPaise = calc.lineProfitPaise
            )
        }

        return invoiceRepository.saveInvoice(
            SaveInvoiceRequest(
                existingInvoiceId = existingInvoiceId,
                invoiceNumber = invoiceNumber,
                customerId = customer?.id,
                customerName = customer?.name ?: "Walk-in Customer",
                customerMobile = customer?.mobile ?: "",
                customerAddress = customer?.address ?: "",
                items = itemInputs,
                subtotalPaise = totals.subtotalPaise,
                itemDiscountTotalPaise = totals.itemDiscountTotalPaise,
                overallDiscountPaise = totals.overallDiscountPaise,
                taxRateBps = totals.taxRateBps,
                taxAmountPaise = totals.taxAmountPaise,
                grandTotalPaise = totals.grandTotalPaise,
                amountReceivedPaise = if (finalize) amountReceivedPaise else 0L,
                paymentMethod = paymentMethod,
                paymentReference = paymentReference,
                estimatedProfitPaise = totals.estimatedProfitPaise,
                notes = notes,
                finalize = finalize
            )
        )
    }

    suspend fun recordPayment(
        invoiceId: Long,
        amountPaise: Long,
        method: String,
        referenceNumber: String,
        notes: String
    ): Result<Long> = paymentRepository.recordPayment(invoiceId, amountPaise, method, referenceNumber, notes)

    suspend fun cancelInvoice(invoiceId: Long): Result<Unit> =
        invoiceRepository.cancelFinalizedInvoice(invoiceId)

    suspend fun deleteDraft(invoiceId: Long): Result<Unit> =
        invoiceRepository.deleteDraftInvoice(invoiceId)
}
