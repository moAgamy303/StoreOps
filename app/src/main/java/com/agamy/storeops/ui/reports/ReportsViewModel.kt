package com.agamy.storeops.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.repository.ExportRepository
import com.agamy.storeops.data.repository.ReportsData
import com.agamy.storeops.data.repository.ReportsPeriod
import com.agamy.storeops.data.repository.ReportsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportsRepository: ReportsRepository ,
    private val exportRepository: ExportRepository

) : ViewModel() {

    private val selectedPeriod =
        MutableStateFlow(ReportsPeriod.TODAY)

    val uiState: StateFlow<ReportsData> =
        selectedPeriod
            .flatMapLatest { period ->
                reportsRepository.observeReports(period)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ReportsData()
            )

    fun selectPeriod(period: ReportsPeriod) {
        selectedPeriod.value = period
    }

    suspend fun buildProductsCsv(): String {
        return exportRepository.buildProductsCsv()
    }

    suspend fun buildInvoicesCsv(): String {
        return exportRepository.buildInvoicesCsv()
    }

}