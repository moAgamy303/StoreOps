package com.agamy.storeops.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CustomerWithBalance(
    val id: Long,
    val name: String,
    val phone: String,
    val notes: String,
    val isArchived: Boolean,
    val createdAt: Long,
    val balance: Long
)

@Dao
interface CustomerDao {

    @Query(
        """
        SELECT
            c.id,
            c.name,
            c.phone,
            c.notes,
            c.isArchived,
            c.createdAt,
            COALESCE((
                SELECT SUM(i.total - i.paidAmount)
                FROM invoices i
                WHERE i.customerId = c.id
                  AND i.status = 'COMPLETED'
            ), 0)
            -
            COALESCE((
                SELECT SUM(p.amount)
                FROM customer_payments p
                WHERE p.customerId = c.id
            ), 0) AS balance
        FROM customers c
        WHERE c.isArchived = 0
        ORDER BY balance DESC, c.name ASC
        """
    )
    fun observeCustomersWithBalance(): Flow<List<CustomerWithBalance>>

    @Query("SELECT * FROM customers WHERE id = :customerId")
    suspend fun getCustomer(customerId: Long): CustomerEntity?

    @Insert
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Query("UPDATE customers SET isArchived = 1 WHERE id = :customerId")
    suspend fun archiveCustomer(customerId: Long)

    @Insert
    suspend fun insertPayment(payment: CustomerPaymentEntity): Long

    @Query(
        """
        SELECT * FROM customer_payments
        WHERE customerId = :customerId
        ORDER BY createdAt DESC, id DESC
        """
    )
    fun observePayments(
        customerId: Long
    ): Flow<List<CustomerPaymentEntity>>

    @Query(
        """
        SELECT
            COALESCE((
                SELECT SUM(i.total - i.paidAmount)
                FROM invoices i
                WHERE i.customerId = :customerId
                  AND i.status = 'COMPLETED'
            ), 0)
            -
            COALESCE((
                SELECT SUM(p.amount)
                FROM customer_payments p
                WHERE p.customerId = :customerId
            ), 0)
        """
    )
    suspend fun getCustomerBalance(customerId: Long): Long

    @Query(
        """
        SELECT * FROM invoices
        WHERE customerId = :customerId
        ORDER BY createdAt DESC, id DESC
        """
    )
    fun observeCustomerInvoices(
        customerId: Long
    ): Flow<List<InvoiceEntity>>
}