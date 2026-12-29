package com.agamy.storeops.ui.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.local.PurchaseEntity
import com.agamy.storeops.data.local.PurchaseItemEntity
import com.agamy.storeops.data.local.SupplierEntity
import com.agamy.storeops.data.repository.ProductRepository
import com.agamy.storeops.data.repository.PurchaseCartItem
import com.agamy.storeops.data.repository.PurchasesRepository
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


data class PurchaseDetails(
    val purchase: PurchaseEntity,
    val items: List<PurchaseItemEntity>
)

data class PurchasesUiState(
    val suppliers: List<SupplierEntity> = emptyList(),
    val purchases: List<PurchaseEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val query: String = "",
    val selectedSupplierId: Long? = null,
    val cartItems: List<PurchaseCartItem> = emptyList(),
    val discountText: String = "",
    val paidText: String = "",
    val selectedDetails: PurchaseDetails? = null,
    val isSaving: Boolean = false,
    val message: String? = null
) {
    val subtotal: Long
        get() = cartItems.sumOf { it.lineTotal }

    val discount: Long
        get() = parseMoneyToPiasters(discountText) ?: 0

    val total: Long
        get() = (subtotal - discount).coerceAtLeast(0)

    val paidAmount: Long
        get() = parseMoneyToPiasters(paidText) ?: 0

    val remaining: Long
        get() = (total - paidAmount).coerceAtLeast(0)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PurchasesViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val purchasesRepository: PurchasesRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedSupplierId = MutableStateFlow<Long?>(null)
    private val cartItems = MutableStateFlow<List<PurchaseCartItem>>(emptyList())
    private val discountText = MutableStateFlow("")
    private val paidText = MutableStateFlow("")
    private val selectedDetails = MutableStateFlow<PurchaseDetails?>(null)
    private val isSaving = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val products = query.flatMapLatest { search ->
        productRepository.observeProducts(search, null)
    }

    val uiState: StateFlow<PurchasesUiState> = combine(
        purchasesRepository.observeSuppliers(),
        purchasesRepository.observePurchases(),
        products,
        query,
        selectedSupplierId,
        cartItems,
        discountText,
        paidText,
        selectedDetails,
        isSaving,
        message
    ) { values ->
        PurchasesUiState(
            suppliers = values[0] as List<SupplierEntity>,
            purchases = values[1] as List<PurchaseEntity>,
            products = values[2] as List<ProductEntity>,
            query = values[3] as String,
            selectedSupplierId = values[4] as Long?,
            cartItems = values[5] as List<PurchaseCartItem>,
            discountText = values[6] as String,
            paidText = values[7] as String,
            selectedDetails = values[8] as PurchaseDetails?,
            isSaving = values[9] as Boolean,
            message = values[10] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PurchasesUiState()
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun selectSupplier(supplierId: Long?) {
        selectedSupplierId.value = supplierId
    }

    fun addSupplier(
        name: String,
        phone: String,
        notes: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val supplierId = purchasesRepository.addSupplier(
                    name = name,
                    phone = phone,
                    notes = notes
                )
                selectedSupplierId.value = supplierId
                onResult(true)
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر إضافة المورد"
                onResult(false)
            }
        }
    }

    fun archiveSupplier(supplierId: Long) {
        viewModelScope.launch {
            try {
                purchasesRepository.archiveSupplier(supplierId)
                if (selectedSupplierId.value == supplierId) {
                    selectedSupplierId.value = null
                }
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر أرشفة المورد"
            }
        }
    }

    fun addToCart(product: ProductEntity) {
        val current = cartItems.value
        val existing = current.firstOrNull { it.product.id == product.id }

        cartItems.value = if (existing == null) {
            current + PurchaseCartItem(
                product = product,
                quantity = 1,
                unitPurchasePrice = product.purchasePrice
            )
        } else {
            current.map { item ->
                if (item.product.id == product.id) {
                    item.copy(quantity = item.quantity + 1)
                } else {
                    item
                }
            }
        }
    }

    fun increaseQuantity(productId: Long) {
        cartItems.value = cartItems.value.map { item ->
            if (item.product.id == productId) {
                item.copy(quantity = item.quantity + 1)
            } else {
                item
            }
        }
    }

    fun decreaseQuantity(productId: Long) {
        cartItems.value = cartItems.value.mapNotNull { item ->
            when {
                item.product.id != productId -> item
                item.quantity > 1 -> item.copy(quantity = item.quantity - 1)
                else -> null
            }
        }
    }

    fun updateUnitPrice(productId: Long, priceText: String) {
        val price = parseMoneyToPiasters(priceText) ?: return
        cartItems.value = cartItems.value.map { item ->
            if (item.product.id == productId) {
                item.copy(unitPurchasePrice = price)
            } else {
                item
            }
        }
    }

    fun removeFromCart(productId: Long) {
        cartItems.value = cartItems.value.filterNot {
            it.product.id == productId
        }
    }

    fun clearCart() {
        cartItems.value = emptyList()
        discountText.value = ""
        paidText.value = ""
    }

    fun onDiscountChange(value: String) {
        discountText.value = value
    }

    fun onPaidChange(value: String) {
        paidText.value = value
    }

    fun savePurchase() {
        val supplierId = selectedSupplierId.value
        if (supplierId == null) {
            message.value = "اختر المورد أولًا"
            return
        }

        if (cartItems.value.isEmpty()) {
            message.value = "أضف منتجًا واحدًا على الأقل"
            return
        }

        val discount = parseMoneyToPiasters(discountText.value)
        if (discount == null) {
            message.value = "قيمة الخصم غير صحيحة"
            return
        }

        val paid = parseMoneyToPiasters(paidText.value)
        if (paid == null) {
            message.value = "قيمة المدفوع غير صحيحة"
            return
        }

        viewModelScope.launch {
            isSaving.value = true
            try {
                val purchaseId = purchasesRepository.createPurchase(
                    supplierId = supplierId,
                    cartItems = cartItems.value,
                    discount = discount,
                    paidAmount = paid
                )
                clearCart()
                message.value = "تم تسجيل عملية الشراء رقم $purchaseId وزيادة المخزون"
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر تسجيل عملية الشراء"
            } finally {
                isSaving.value = false
            }
        }
    }

    fun openPurchase(purchaseId: Long) {
        viewModelScope.launch {
            try {
                val result = purchasesRepository.getPurchaseDetails(purchaseId)
                selectedDetails.value = result?.let { (purchase, items) ->
                    PurchaseDetails(purchase, items)
                }
                if (result == null) {
                    message.value = "عملية الشراء غير موجودة"
                }
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر فتح عملية الشراء"
            }
        }
    }

    fun closePurchase() {
        selectedDetails.value = null
    }

    fun cancelSelectedPurchase() {
        val purchaseId = selectedDetails.value?.purchase?.id ?: return

        viewModelScope.launch {
            try {
                purchasesRepository.cancelPurchase(purchaseId)
                val result = purchasesRepository.getPurchaseDetails(purchaseId)
                selectedDetails.value = result?.let { (purchase, items) ->
                    PurchaseDetails(purchase, items)
                }
                message.value = "تم إلغاء عملية الشراء وخصم الكميات من المخزون"
            } catch (e: Exception) {
                message.value = e.message ?: "تعذر إلغاء عملية الشراء"
            }
        }
    }

    fun clearMessage() {
        message.value = null
    }
}

private fun parseMoneyToPiasters(text: String): Long? {
    val clean = text.trim()
    if (clean.isEmpty()) return 0

    val value = clean.toDoubleOrNull() ?: return null
    if (value < 0) return null

    return kotlin.math.round(value * 100).toLong()
}
