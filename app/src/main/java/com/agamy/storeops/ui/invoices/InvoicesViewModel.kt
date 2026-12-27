package com.agamy.storeops.ui.invoices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.local.InvoiceEntity
import com.agamy.storeops.data.local.InvoiceItemEntity
import com.agamy.storeops.data.repository.SalesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InvoiceDetails(
    val invoice: InvoiceEntity,
    val items: List<InvoiceItemEntity>
)

data class InvoicesUiState(
    val invoices: List<InvoiceEntity> = emptyList(),
    val selectedDetails: InvoiceDetails? = null,
    val isLoadingDetails: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class InvoicesViewModel @Inject constructor(
    private val salesRepository: SalesRepository
) : ViewModel() {

    private val selectedDetails = MutableStateFlow<InvoiceDetails?>(null)
    private val isLoadingDetails = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InvoicesUiState> = combine(
        salesRepository.observeInvoices(),
        selectedDetails,
        isLoadingDetails,
        message
    ) { invoices, details, loading, currentMessage ->
        InvoicesUiState(
            invoices = invoices,
            selectedDetails = details,
            isLoadingDetails = loading,
            message = currentMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InvoicesUiState()
    )

    fun openInvoice(invoiceId: Long) {
        viewModelScope.launch {
            isLoadingDetails.value = true
            try {
                val result = salesRepository.getInvoiceDetails(invoiceId)
                selectedDetails.value = result?.let { (invoice, items) ->
                    InvoiceDetails(invoice, items)
                }
                if (result == null) {
                    message.value = "الفاتورة غير موجودة"
                }
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر فتح الفاتورة"
            } finally {
                isLoadingDetails.value = false
            }
        }
    }

    fun closeInvoice() {
        selectedDetails.value = null
    }

    fun cancelSelectedInvoice() {
        val invoiceId = selectedDetails.value?.invoice?.id ?: return

        viewModelScope.launch {
            try {
                salesRepository.cancelInvoice(invoiceId)
                val result = salesRepository.getInvoiceDetails(invoiceId)
                selectedDetails.value = result?.let { (invoice, items) ->
                    InvoiceDetails(invoice, items)
                }
                message.value = "تم إلغاء الفاتورة ورجوع المخزون"
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر إلغاء الفاتورة"
            }
        }
    }

    fun clearMessage() {
        message.value = null
    }
}