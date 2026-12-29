package com.agamy.storeops.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey


enum class PaymentMethod {
    CASH, CARD, CREDIT
}

enum class InvoiceStatus {
    COMPLETED, CANCELLED
}


@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("createdAt"),
        Index("customerId")
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subtotal: Long,
    val discount: Long = 0,
    val total: Long,
    val paidAmount: Long,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val status: InvoiceStatus = InvoiceStatus.COMPLETED,
    val customerId: Long? = null,
    val createdAt: Long = System.currentTimeMillis() ,

)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("invoiceId"),
        Index("productId")
    ]
)
data class InvoiceItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productId: Long,
    val productName: String,
    val unitSalePrice: Long,
    val unitPurchasePrice: Long,
    val quantity: Int,
    val lineTotal: Long
)
