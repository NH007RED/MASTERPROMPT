package com.nh.shopbillmanager.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.data.dao.DailySalesPoint
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.repository.CustomerRepository
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.ProductRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository
import com.nh.shopbillmanager.utils.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val shopName: String = "NH Retail Store",
    val currencySymbol: String = "₹",
    val todaySalesPaise: Long = 0L,
    val monthlySalesPaise: Long = 0L,
    val totalBills: Int = 0,
    val totalCustomers: Int = 0,
    val totalProducts: Int = 0,
    val totalPaidPaise: Long = 0L,
    val totalDuePaise: Long = 0L,
    val estimatedProfitPaise: Long = 0L,
    val salesGraph: List<DailySalesPoint> = emptyList(),
    val recentInvoices: List<InvoiceEntity> = emptyList(),
    val recentCustomers: List<CustomerEntity> = emptyList(),
    val lowStockProducts: List<ProductEntity> = emptyList()
)

class DashboardViewModel(
    invoiceRepository: InvoiceRepository,
    customerRepository: CustomerRepository,
    productRepository: ProductRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val todayStart = DateUtils.startOfToday()
    private val todayEnd = DateUtils.endOfToday()
    private val monthStart = DateUtils.startOfMonth()
    private val sevenDaysStart = DateUtils.daysAgoStart(6)

    private val countsFlow = combine(
        invoiceRepository.observeSalesBetween(todayStart, todayEnd),
        invoiceRepository.observeSalesBetween(monthStart, todayEnd),
        invoiceRepository.observeOverallSummary(),
        customerRepository.observeCount(),
        productRepository.observeProductCount()
    ) { todaySales, monthlySales, overall, customerCount, productCount ->
        DashboardMetrics(todaySales, monthlySales, overall, customerCount, productCount)
    }

    private val listsFlow = combine(
        invoiceRepository.observeDailySalesBetween(sevenDaysStart, todayEnd),
        invoiceRepository.observeRecent(5),
        customerRepository.observeRecent(5),
        productRepository.observeLowStockProducts(),
        settingsRepository.observeSettings()
    ) { graph, recentBills, recentCusts, lowStock, settings ->
        DashboardLists(graph, recentBills, recentCusts, lowStock, settings)
    }

    val uiState: StateFlow<DashboardUiState> = combine(countsFlow, listsFlow) { m, l ->
        DashboardUiState(
            shopName = l.settings.shopName,
            currencySymbol = l.settings.currencySymbol.ifBlank { "₹" },
            todaySalesPaise = m.todaySales,
            monthlySalesPaise = m.monthlySales,
            totalBills = m.overall.billCount,
            totalCustomers = m.customerCount,
            totalProducts = m.productCount,
            totalPaidPaise = m.overall.totalPaidPaise,
            totalDuePaise = m.overall.totalDuePaise,
            estimatedProfitPaise = m.overall.estimatedProfitPaise,
            salesGraph = l.graph,
            recentInvoices = l.recentBills,
            recentCustomers = l.recentCusts,
            lowStockProducts = l.lowStock
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    private data class DashboardMetrics(
        val todaySales: Long,
        val monthlySales: Long,
        val overall: SalesSummaryRow,
        val customerCount: Int,
        val productCount: Int
    )

    private data class DashboardLists(
        val graph: List<DailySalesPoint>,
        val recentBills: List<InvoiceEntity>,
        val recentCusts: List<CustomerEntity>,
        val lowStock: List<ProductEntity>,
        val settings: ShopSettingsEntity
    )
}
