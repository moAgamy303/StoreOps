package com.agamy.storeops.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.local.CustomerPaymentEntity
import com.agamy.storeops.data.local.CustomerWithBalance
import com.agamy.storeops.data.local.InvoiceEntity
import com.agamy.storeops.data.repository.CustomersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.round

data class CustomersUiState(
    val customers: List<CustomerWithBalance> = emptyList(),
    val selectedCustomerId: Long? = null,
    val invoices: List<InvoiceEntity> = emptyList(),
    val payments: List<CustomerPaymentEntity> = emptyList(),
    val message: String? = null
) {
    val selectedCustomer: CustomerWithBalance?
        get() = customers.firstOrNull { it.id == selectedCustomerId }

    val totalOutstanding: Long
        get() = customers.sumOf { it.balance.coerceAtLeast(0) }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CustomersViewModel @Inject constructor(
    private val customersRepository: CustomersRepository
) : ViewModel() {

    private val selectedCustomerId = MutableStateFlow<Long?>(null)
    private val message = MutableStateFlow<String?>(null)

    private val invoices = selectedCustomerId.flatMapLatest { customerId ->
        if (customerId == null) {
            flowOf(emptyList())
        } else {
            customersRepository.observeCustomerInvoices(customerId)
        }
    }

    private val payments = selectedCustomerId.flatMapLatest { customerId ->
        if (customerId == null) {
            flowOf(emptyList())
        } else {
            customersRepository.observePayments(customerId)
        }
    }

    val uiState: StateFlow<CustomersUiState> = combine(
        customersRepository.observeCustomersWithBalance(),
        selectedCustomerId,
        invoices,
        payments,
        message
    ) { customers, selectedId, customerInvoices, customerPayments, currentMessage ->
        CustomersUiState(
            customers = customers,
            selectedCustomerId = selectedId,
            invoices = customerInvoices,
            payments = customerPayments,
            message = currentMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomersUiState()
    )

    fun selectCustomer(customerId: Long?) {
        selectedCustomerId.value = customerId
    }

    fun addCustomer(
        name: String,
        phone: String,
        notes: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val customerId = customersRepository.addCustomer(
                    name = name,
                    phone = phone,
                    notes = notes
                )
                selectedCustomerId.value = customerId
                onResult(true)
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر إضافة العميل"
                onResult(false)
            }
        }
    }

    fun archiveCustomer(customerId: Long) {
        viewModelScope.launch {
            try {
                customersRepository.archiveCustomer(customerId)
                if (selectedCustomerId.value == customerId) {
                    selectedCustomerId.value = null
                }
                message.value = "تمت أرشفة العميل"
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر أرشفة العميل"
            }
        }
    }

    fun addPayment(
        amountText: String,
        note: String,
        onResult: (Boolean) -> Unit
    ) {
        val customerId = selectedCustomerId.value
        if (customerId == null) {
            message.value = "اختر العميل أولًا"
            onResult(false)
            return
        }

        val amount = parseMoneyToPiasters(amountText)
        if (amount == null || amount <= 0) {
            message.value = "قيمة الدفعة غير صحيحة"
            onResult(false)
            return
        }

        viewModelScope.launch {
            try {
                customersRepository.addPayment(
                    customerId = customerId,
                    amount = amount,
                    note = note
                )
                message.value = "تم تسجيل دفعة السداد"
                onResult(true)
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر تسجيل الدفعة"
                onResult(false)
            }
        }
    }

    fun clearMessage() {
        message.value = null
    }
}

private fun parseMoneyToPiasters(text: String): Long? {
    val clean = text.trim()
    if (clean.isEmpty()) return null

    val value = clean.toDoubleOrNull() ?: return null
    if (value < 0) return null

    return round(value * 100).toLong()
}