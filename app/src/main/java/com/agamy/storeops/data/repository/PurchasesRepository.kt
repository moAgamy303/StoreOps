package com.agamy.storeops.data.repository

import androidx.room.withTransaction
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.local.PurchaseDao
import com.agamy.storeops.data.local.PurchaseEntity
import com.agamy.storeops.data.local.PurchaseItemEntity
import com.agamy.storeops.data.local.PurchaseStatus
import com.agamy.storeops.data.local.StockMovementDao
import com.agamy.storeops.data.local.StockMovementEntity
import com.agamy.storeops.data.local.StockMovementReason
import com.agamy.storeops.data.local.StoreOpsDatabase
import com.agamy.storeops.data.local.SupplierDao
import com.agamy.storeops.data.local.SupplierEntity
import javax.inject.Inject
import javax.inject.Singleton


data class PurchaseCartItem(
    val product: ProductEntity,
    val quantity: Int,
    val unitPurchasePrice: Long
) {
    val lineTotal: Long
        get() = unitPurchasePrice * quantity
}
@Singleton
class PurchasesRepository @Inject constructor(
    private val database: StoreOpsDatabase,
    private val supplierDao: SupplierDao,
    private val purchaseDao: PurchaseDao,
    private val productDao: ProductDao,
    private val stockMovementDao: StockMovementDao
) {

    fun observeSuppliers() = supplierDao.observeSuppliers()

    fun observePurchases() = purchaseDao.observePurchases()

    fun observeSupplierBalance(supplierId: Long) =
        purchaseDao.observeSupplierBalance(supplierId)

    suspend fun addSupplier(
        name: String,
        phone: String,
        notes: String
    ): Long {
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "اسم المورد مطلوب" }

        return supplierDao.insertSupplier(
            SupplierEntity(
                name = cleanName,
                phone = phone.trim(),
                notes = notes.trim()
            )
        )
    }

    suspend fun updateSupplier(supplier: SupplierEntity) {
        require(supplier.name.isNotBlank()) { "اسم المورد مطلوب" }
        supplierDao.updateSupplier(
            supplier.copy(
                name = supplier.name.trim(),
                phone = supplier.phone.trim(),
                notes = supplier.notes.trim()
            )
        )
    }

    suspend fun archiveSupplier(supplierId: Long) {
        supplierDao.archiveSupplier(supplierId)
    }

    suspend fun createPurchase(
        supplierId: Long,
        cartItems: List<PurchaseCartItem>,
        discount: Long,
        paidAmount: Long
    ): Long {
        require(cartItems.isNotEmpty()) { "أضف منتجًا واحدًا على الأقل" }
        require(discount >= 0) { "الخصم لا يمكن أن يكون سالبًا" }
        require(paidAmount >= 0) { "المدفوع لا يمكن أن يكون سالبًا" }

        return database.withTransaction {
            val supplier = supplierDao.getSupplier(supplierId)
                ?: error("المورد غير موجود")

            require(!supplier.isArchived) { "المورد مؤرشف" }

            val preparedItems = cartItems.map { cartItem ->
                require(cartItem.quantity > 0) {
                    "كمية ${cartItem.product.name} غير صحيحة"
                }
                require(cartItem.unitPurchasePrice >= 0) {
                    "سعر شراء ${cartItem.product.name} غير صحيح"
                }

                val product = productDao.getProduct(cartItem.product.id)
                    ?: error("المنتج ${cartItem.product.name} غير موجود")

                require(!product.isArchived) {
                    "المنتج ${product.name} مؤرشف"
                }

                cartItem.copy(product = product)
            }

            val subtotal = preparedItems.sumOf { it.lineTotal }
            require(discount <= subtotal) {
                "الخصم أكبر من إجمالي الشراء"
            }

            val total = subtotal - discount
            require(paidAmount <= total) {
                "المدفوع أكبر من إجمالي الشراء"
            }

            val purchaseId = purchaseDao.insertPurchase(
                PurchaseEntity(
                    supplierId = supplierId,
                    subtotal = subtotal,
                    discount = discount,
                    total = total,
                    paidAmount = paidAmount
                )
            )

            purchaseDao.insertItems(
                preparedItems.map { item ->
                    PurchaseItemEntity(
                        purchaseId = purchaseId,
                        productId = item.product.id,
                        productName = item.product.name,
                        unitPurchasePrice = item.unitPurchasePrice,
                        quantity = item.quantity,
                        lineTotal = item.lineTotal
                    )
                }
            )

            val now = System.currentTimeMillis()

            preparedItems.forEach { item ->
                productDao.changeStock(
                    productId = item.product.id,
                    quantityChange = item.quantity,
                    updatedAt = now
                )

                val updatedProduct = productDao.getProduct(item.product.id)
                    ?: error("تعذر تحديث المنتج ${item.product.name}")

                productDao.updateProduct(
                    updatedProduct.copy(
                        purchasePrice = item.unitPurchasePrice,
                        updatedAt = now
                    )
                )

                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = item.product.id,
                        quantityChange = item.quantity,
                        reason = StockMovementReason.PURCHASE,
                        referenceId = purchaseId
                    )
                )
            }

            purchaseId
        }
    }

    suspend fun getPurchaseDetails(
        purchaseId: Long
    ): Pair<PurchaseEntity, List<PurchaseItemEntity>>? {
        val purchase = purchaseDao.getPurchase(purchaseId) ?: return null
        val items = purchaseDao.getItems(purchaseId)
        return purchase to items
    }

    suspend fun cancelPurchase(purchaseId: Long) {
        database.withTransaction {
            val purchase = purchaseDao.getPurchase(purchaseId)
                ?: error("عملية الشراء غير موجودة")

            require(purchase.status == PurchaseStatus.COMPLETED) {
                "عملية الشراء ملغاة بالفعل"
            }

            val items = purchaseDao.getItems(purchaseId)
            val now = System.currentTimeMillis()

            items.forEach { item ->
                val product = productDao.getProduct(item.productId)
                    ?: error("المنتج ${item.productName} غير موجود")

                require(product.stockQuantity >= item.quantity) {
                    "لا يمكن إلغاء الشراء لأن جزءًا من ${item.productName} تم بيعه أو استخدامه"
                }
            }

            items.forEach { item ->
                productDao.changeStock(
                    productId = item.productId,
                    quantityChange = -item.quantity,
                    updatedAt = now
                )

                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = item.productId,
                        quantityChange = -item.quantity,
                        reason = StockMovementReason.PURCHASE_CANCELLED,
                        referenceId = purchaseId
                    )
                )
            }

            purchaseDao.updateStatus(
                purchaseId = purchaseId,
                status = PurchaseStatus.CANCELLED
            )
        }
    }
}