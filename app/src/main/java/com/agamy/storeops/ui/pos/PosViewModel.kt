package com.agamy.storeops.ui.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.local.CustomerWithBalance
import com.agamy.storeops.data.local.PaymentMethod
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.repository.CartItem
import com.agamy.storeops.data.repository.CustomersRepository
import com.agamy.storeops.data.repository.ProductRepository
import com.agamy.storeops.data.repository.SalesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.round
import kotlinx.coroutines.flow.combine


data class PosUiState(
    val products: List<ProductEntity> = emptyList(),
    val query: String = "",
    val cartItems: List<CartItem> = emptyList(),
    val discountText: String = "",
    val paidText: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val isCheckingOut: Boolean = false,
    val message: String? = null,
    val customers: List<CustomerWithBalance> = emptyList(),
    val selectedCustomerId: Long? = null
) {
    val subtotal: Long
        get() = cartItems.sumOf { it.lineTotal }

    val discount: Long
        get() = parseMoney(discountText) ?: 0

    val total: Long
        get() = (subtotal - discount).coerceAtLeast(0)

    val paidAmount: Long
        get() = parseMoney(paidText) ?: 0

    val change: Long
        get() = (paidAmount - total).coerceAtLeast(0)

    val remaining: Long
        get() = (total - paidAmount).coerceAtLeast(0)

    companion object {
        fun parseMoney(text: String): Long? {
            val pounds = text.trim().replace(',', '.').toDoubleOrNull()
                ?: return null
            return round(pounds * 100).toLong()
        }
    }


}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PosViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val salesRepository: SalesRepository ,
    private val customersRepository: CustomersRepository

) : ViewModel() {

    private val query = MutableStateFlow("")
    private val cart = MutableStateFlow<List<CartItem>>(emptyList())
    private val discountText = MutableStateFlow("")
    private val paidText = MutableStateFlow("")
    private val paymentMethod = MutableStateFlow(PaymentMethod.CASH)
    private val isCheckingOut = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)
    private val selectedCustomerId = MutableStateFlow<Long?>(null)


    private val products = query.flatMapLatest { search ->
        productRepository.observeProducts(search, null)
    }
    val uiState: StateFlow<PosUiState> = combine(
        products,
        query,
        cart,
        discountText,
        paidText,
        paymentMethod,
        isCheckingOut,
        message,
        customersRepository.observeCustomersWithBalance(),
        selectedCustomerId
    ) { values ->
        PosUiState(
            products = values[0] as List<ProductEntity>,
            query = values[1] as String,
            cartItems = values[2] as List<CartItem>,
            discountText = values[3] as String,
            paidText = values[4] as String,
            paymentMethod = values[5] as PaymentMethod,
            isCheckingOut = values[6] as Boolean,
            message = values[7] as String?,
            customers = values[8] as List<CustomerWithBalance>,
            selectedCustomerId = values[9] as Long?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PosUiState()
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun addToCart(product: ProductEntity) {
        if (product.stockQuantity <= 0) {
            message.value = "المنتج غير متوفر: ${product.name}"
            return
        }

        val current = cart.value
        val existing = current.firstOrNull { it.product.id == product.id }

        cart.value = when {
            existing == null -> current + CartItem(product, 1)
            existing.quantity >= product.stockQuantity -> {
                message.value = "وصلت لأقصى مخزون متاح: ${product.name}"
                current
            }
            else -> current.map { item ->
                if (item.product.id == product.id) {
                    item.copy(quantity = item.quantity + 1)
                } else {
                    item
                }
            }
        }
    }

    fun addProductByBarcode(barcode: String) {
        viewModelScope.launch {
            val product = productRepository.getProductByBarcode(barcode)

            if (product == null) {
                message.value = "لا يوجد منتج بالباركود: $barcode"
            } else {
                addToCart(product)
            }
        }
    }

    fun increaseQuantity(productId: Long) {
        cart.value = cart.value.map { item ->
            if (
                item.product.id == productId &&
                item.quantity < item.product.stockQuantity
            ) {
                item.copy(quantity = item.quantity + 1)
            } else {
                item
            }
        }
    }

    fun decreaseQuantity(productId: Long) {
        cart.value = cart.value.mapNotNull { item ->
            when {
                item.product.id != productId -> item
                item.quantity <= 1 -> null
                else -> item.copy(quantity = item.quantity - 1)
            }
        }
    }

    fun removeFromCart(productId: Long) {
        cart.value = cart.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        cart.value = emptyList()
        discountText.value = ""
        paidText.value = ""
    }

    fun onDiscountChange(value: String) {
        discountText.value = value
    }

    fun onPaidChange(value: String) {
        paidText.value = value
    }

    fun onPaymentMethodChange(value: PaymentMethod) {
        paymentMethod.value = value
    }



    fun clearMessage() {
        message.value = null
    }

    fun checkout() {
        val state = uiState.value
        if (state.cartItems.isEmpty()) {
            message.value = "السلة فارغة"
            return
        }
        if (PosUiState.parseMoney(state.discountText.ifBlank { "0" }) == null) {
            message.value = "الخصم غير صحيح"
            return
        }
        if (PosUiState.parseMoney(state.paidText.ifBlank { "0" }) == null) {
            message.value = "المبلغ المدفوع غير صحيح"
            return
        }

        viewModelScope.launch {
            isCheckingOut.value = true
            try {
                val invoiceId = salesRepository.checkout(
                    cartItems = state.cartItems,
                    discount = state.discount,
                    paidAmount = state.paidAmount,
                    paymentMethod = state.paymentMethod,
                    customerId = state.selectedCustomerId
                )
                clearCart()
                selectedCustomerId.value = null
                message.value = "تم حفظ الفاتورة رقم $invoiceId"
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر حفظ الفاتورة"
            } finally {
                isCheckingOut.value = false
            }
        }
    }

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
}