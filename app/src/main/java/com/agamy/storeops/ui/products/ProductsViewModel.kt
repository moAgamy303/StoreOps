package com.agamy.storeops.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agamy.storeops.data.local.CategoryEntity
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.repository.ProductRepository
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


data class ProductsUiState(
    val products: List<ProductEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val query: String = "",
    val selectedCategoryId: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel

class ProductsViewModel @Inject constructor(
    private val repository: ProductRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _selectedCategoryId = MutableStateFlow<Long?>(null)

    private val productsFlow = combine(_query, _selectedCategoryId) { query, categoryId ->
        query to categoryId
    }.flatMapLatest { (query, categoryId) ->
        repository.observeProducts(query, categoryId)
    }


    val uiState: StateFlow<ProductsUiState> = combine(
        productsFlow,
        repository.observeCategories(),
        _query,
        _selectedCategoryId
    ) { products, categories, query, categoryId ->
        ProductsUiState(
            products = products,
            categories = categories,
            query = query,
            selectedCategoryId = categoryId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProductsUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedDemoDataIfEmpty()
        }
    }


    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onCategorySelected(categoryId: Long?) {
        _selectedCategoryId.value = categoryId
    }

    fun archiveProduct(productId: Long) {
        viewModelScope.launch {
            repository.archiveProduct(productId)
        }
    }


    fun addProduct(
        name: String,
        barcode: String,
        categoryId: Long?,
        purchasePriceText: String,
        salePriceText: String,
        stockText: String,
        thresholdText: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val purchasePrice = parseMoneyToPiasters(purchasePriceText)
        val salePrice = parseMoneyToPiasters(salePriceText)
        val stock = stockText.toIntOrNull()
        val threshold = thresholdText.toIntOrNull()

        when {
            name.isBlank() -> onResult(false, "اكتب اسم المنتج")
            purchasePrice == null || purchasePrice < 0 ->
                onResult(false, "سعر الشراء غير صحيح")
            salePrice == null || salePrice <= 0 ->
                onResult(false, "سعر البيع غير صحيح")
            stock == null || stock < 0 ->
                onResult(false, "الكمية غير صحيحة")
            threshold == null || threshold < 0 ->
                onResult(false, "حد التنبيه غير صحيح")
            else -> {
                viewModelScope.launch {
                    try {
                        repository.addProduct(
                            ProductEntity(
                                name = name.trim(),
                                barcode = barcode.trim().ifBlank { null },
                                categoryId = categoryId,
                                purchasePrice = purchasePrice,
                                salePrice = salePrice,
                                stockQuantity = stock,
                                lowStockThreshold = threshold
                            )
                        )
                        onResult(true, "تمت إضافة المنتج")
                    } catch (e: Exception) {
                        onResult(false, "تعذر الحفظ، غالبًا الباركود مستخدم من قبل")
                    }
                }
            }
        }
    }

    private fun parseMoneyToPiasters(text: String): Long? {
        val normalized = text.trim().replace(',', '.')
        val pounds = normalized.toDoubleOrNull() ?: return null
        return kotlin.math.round(pounds * 100).toLong()
    }


    fun updateProduct(
        original: ProductEntity,
        name: String,
        barcode: String,
        categoryId: Long?,
        purchasePriceText: String,
        salePriceText: String,
        stockText: String,
        thresholdText: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val purchasePrice = parseMoneyToPiasters(purchasePriceText)
        val salePrice = parseMoneyToPiasters(salePriceText)
        val stock = stockText.toIntOrNull()
        val threshold = thresholdText.toIntOrNull()

        when {
            name.isBlank() -> onResult(false, "اكتب اسم المنتج")
            purchasePrice == null || purchasePrice < 0 ->
                onResult(false, "سعر الشراء غير صحيح")
            salePrice == null || salePrice <= 0 ->
                onResult(false, "سعر البيع غير صحيح")
            stock == null || stock < 0 ->
                onResult(false, "الكمية غير صحيحة")
            threshold == null || threshold < 0 ->
                onResult(false, "حد التنبيه غير صحيح")
            else -> viewModelScope.launch {
                try {
                    repository.updateProduct(
                        original.copy(
                            name = name.trim(),
                            barcode = barcode.trim().ifBlank { null },
                            categoryId = categoryId,
                            purchasePrice = purchasePrice,
                            salePrice = salePrice,
                            stockQuantity = stock,
                            lowStockThreshold = threshold
                        )
                    )
                    onResult(true, "تم حفظ التعديلات")
                } catch (e: Exception) {
                    onResult(false, "تعذر الحفظ، غالبًا الباركود مستخدم من قبل")
                }
            }
        }
    }

    fun archiveProduct(productId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repository.archiveProduct(productId)
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }


    fun addCategory(name: String, onResult: (Boolean, String) -> Unit) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onResult(false, "اكتب اسم التصنيف")
            return
        }

        val alreadyExists = uiState.value.categories.any {
            it.name.equals(cleanName, ignoreCase = true)
        }
        if (alreadyExists) {
            onResult(false, "التصنيف ده موجود بالفعل")
            return
        }

        viewModelScope.launch {
            try {
                repository.addCategory(cleanName)
                onResult(true, "تمت إضافة التصنيف")
            } catch (e: Exception) {
                onResult(false, "تعذر إضافة التصنيف")
            }
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
            if (_selectedCategoryId.value == categoryId) {
                _selectedCategoryId.value = null
            }
        }
    }

}