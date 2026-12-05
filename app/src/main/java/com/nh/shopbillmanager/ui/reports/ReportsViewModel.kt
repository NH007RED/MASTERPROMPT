package com.nh.shopbillmanager.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.data.dao.BestSellingProductRow
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository
import com.nh.shopbillmanager.domain.model.ReportPeriod
import com.nh.shopbillmanager.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class ReportUiState(
    val period: ReportPeriod = ReportPeriod.MONTHLY,
    val startMillis: Long = DateUtils.startOfMonth(),
    val endMillis: Long = DateUtils.endOfToday(),
    val summary: SalesSummaryRow = SalesSummaryRow(0L, 0L, 0L, 0L, 0L, 0L, 0),
    val bestSelling: List<BestSellingProductRow> = emptyList(),
    val settings: ShopSettingsEntity = ShopSettingsEntity()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val invoiceRepository: InvoiceRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    private val customRange = MutableStateFlow(DateUtils.startOfMonth() to DateUtils.endOfToday())

    private val activeRange = combine(selectedPeriod, customRange) { period, custom ->
        val range = when (period) {
            ReportPeriod.DAILY -> DateUtils.startOfToday() to DateUtils.endOfToday()
            ReportPeriod.WEEKLY -> DateUtils.startOfWeek() to DateUtils.endOfToday()
            ReportPeriod.MONTHLY -> DateUtils.startOfMonth() to DateUtils.endOfToday()
            ReportPeriod.YEARLY -> DateUtils.startOfYear() to DateUtils.endOfToday()
            ReportPeriod.CUSTOM -> custom
        }
        Triple(period, range.first, range.second)
    }

    val uiState: StateFlow<ReportUiState> = activeRange.flatMapLatest { (period, start, end) ->
        combine(
            invoiceRepository.observeSalesSummaryBetween(start, end),
            invoiceRepository.observeBestSellingProducts(start, end, 10),
            settingsRepository.observeSettings()
        ) { summary, best, settings ->
            ReportUiState(
                period = period,
                startMillis = start,
                endMillis = end,
                summary = summary,
                bestSelling = best,
                settings = settings
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportUiState())

    fun selectPeriod(period: ReportPeriod) {
        selectedPeriod.value = period
    }

    fun setCustomRange(startMillis: Long, endMillis: Long) {
        customRange.value = minOf(startMillis, endMillis) to maxOf(startMillis, endMillis)
        selectedPeriod.value = ReportPeriod.CUSTOM
    }
}
