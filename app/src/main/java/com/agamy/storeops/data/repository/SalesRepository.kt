package com.agamy.storeops.data.repository

import androidx.room.withTransaction
import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.InvoiceDao
import com.agamy.storeops.data.local.InvoiceEntity
import com.agamy.storeops.data.local.InvoiceItemEntity
import com.agamy.storeops.data.local.InvoiceStatus
import com.agamy.storeops.data.local.PaymentMethod
import com.agamy.storeops.data.local.ProductDao
import com.agamy.storeops.data.local.ProductEntity
import com.agamy.storeops.data.local.StockMovementDao
import com.agamy.storeops.data.local.StockMovementEntity
import com.agamy.storeops.data.local.StockMovementReason
import com.agamy.storeops.data.local.StoreOpsDatabase
import javax.inject.Inject
import javax.inject.Singleton


data class CartItem(
    val product: ProductEntity,
    val quantity: Int
) {
    val lineTotal: Long
        get() = product.salePrice * quantity
}

@Singleton
class SalesRepository @Inject constructor(
    private val database: StoreOpsDatabase,
    private val productDao: ProductDao,
    private val invoiceDao: InvoiceDao,
    private val stockMovementDao: StockMovementDao ,
    private val customerDao: CustomerDao

) {

    suspend fun checkout(
        cartItems: List<CartItem>,
        discount: Long,
        paidAmount: Long,
        paymentMethod: PaymentMethod,
        customerId: Long? = null
    ): Long {
        require(cartItems.isNotEmpty()) { "السلة فارغة" }
        require(discount >= 0) { "الخصم غير صحيح" }
        require(paidAmount >= 0) { "المبلغ المدفوع غير صحيح" }

        return database.withTransaction {
            val currentProducts = cartItems.map { item ->
                val product = productDao.getProduct(item.product.id)
                    ?: error("منتج غير موجود: ${item.product.name}")

                require(!product.isArchived) {
                    "المنتج مؤرشف: ${product.name}"
                }
                require(item.quantity > 0) {
                    "كمية غير صحيحة: ${product.name}"
                }
                require(product.stockQuantity >= item.quantity) {
                    "المخزون لا يكفي: ${product.name}"
                }

                CartItem(product, item.quantity)
            }

            val subtotal = currentProducts.sumOf { it.lineTotal }
            require(discount <= subtotal) { "الخصم أكبر من إجمالي الفاتورة" }

            val total = subtotal - discount
            val remaining = (total - paidAmount).coerceAtLeast(0)

            if (remaining > 0 || paymentMethod == PaymentMethod.CREDIT) {
                require(customerId != null) {
                    "اختر العميل لأن الفاتورة فيها مبلغ آجل"
                }
            }

            if (customerId != null) {
                val customer = customerDao.getCustomer(customerId)
                    ?: error("العميل غير موجود")

                require(!customer.isArchived) { "العميل مؤرشف" }
            }
            val invoiceId = invoiceDao.insertInvoice(
                InvoiceEntity(
                    subtotal = subtotal,
                    discount = discount,
                    total = total,
                    paidAmount = paidAmount,
                    paymentMethod = paymentMethod ,
                    customerId = customerId

                )
            )

            invoiceDao.insertItems(
                currentProducts.map { item ->
                    InvoiceItemEntity(
                        invoiceId = invoiceId,
                        productId = item.product.id,
                        productName = item.product.name,
                        unitSalePrice = item.product.salePrice,
                        unitPurchasePrice = item.product.purchasePrice,
                        quantity = item.quantity,
                        lineTotal = item.lineTotal
                    )
                }
            )

            currentProducts.forEach { item ->
                productDao.changeStock(
                    productId = item.product.id,
                    quantityChange = -item.quantity,
                    updatedAt = System.currentTimeMillis()
                )
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = item.product.id,
                        quantityChange = -item.quantity,
                        reason = StockMovementReason.SALE,
                        referenceId = invoiceId
                    )
                )
            }

            invoiceId
        }
    }

    fun observeInvoices() = invoiceDao.observeInvoices()

    suspend fun getInvoiceDetails(invoiceId: Long): Pair<InvoiceEntity, List<InvoiceItemEntity>>? {
        val invoice = invoiceDao.getInvoice(invoiceId) ?: return null
        val items = invoiceDao.getItems(invoiceId)
        return invoice to items
    }

    suspend fun cancelInvoice(invoiceId: Long) {
        database.withTransaction {
            val invoice = invoiceDao.getInvoice(invoiceId)
                ?: error("الفاتورة غير موجودة")

            require(invoice.status == InvoiceStatus.COMPLETED) {
                "الفاتورة ملغاة بالفعل"
            }

            val items = invoiceDao.getItems(invoiceId)

            items.forEach { item ->
                productDao.changeStock(
                    productId = item.productId,
                    quantityChange = item.quantity,
                    updatedAt = System.currentTimeMillis()
                )
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = item.productId,
                        quantityChange = item.quantity,
                        reason = StockMovementReason.INVOICE_CANCELLED,
                        referenceId = invoiceId
                    )
                )
            }

            invoiceDao.updateStatus(invoiceId, InvoiceStatus.CANCELLED)
        }
    }
}