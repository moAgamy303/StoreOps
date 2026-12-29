package com.agamy.storeops.data.repository

import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.CustomerEntity
import com.agamy.storeops.data.local.CustomerPaymentEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomersRepository @Inject constructor(
    private val customerDao: CustomerDao
) {

    fun observeCustomersWithBalance() =
        customerDao.observeCustomersWithBalance()

    fun observeCustomerInvoices(customerId: Long) =
        customerDao.observeCustomerInvoices(customerId)

    fun observePayments(customerId: Long) =
        customerDao.observePayments(customerId)

    suspend fun addCustomer(
        name: String,
        phone: String,
        notes: String
    ): Long {
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "اسم العميل مطلوب" }

        return customerDao.insertCustomer(
            CustomerEntity(
                name = cleanName,
                phone = phone.trim(),
                notes = notes.trim()
            )
        )
    }

    suspend fun updateCustomer(customer: CustomerEntity) {
        require(customer.name.isNotBlank()) { "اسم العميل مطلوب" }

        customerDao.updateCustomer(
            customer.copy(
                name = customer.name.trim(),
                phone = customer.phone.trim(),
                notes = customer.notes.trim()
            )
        )
    }

    suspend fun archiveCustomer(customerId: Long) {
        val balance = customerDao.getCustomerBalance(customerId)
        require(balance <= 0) {
            "لا يمكن أرشفة عميل عليه مبلغ متبقٍ"
        }
        customerDao.archiveCustomer(customerId)
    }

    suspend fun addPayment(
        customerId: Long,
        amount: Long,
        note: String
    ): Long {
        require(amount > 0) { "قيمة الدفعة يجب أن تكون أكبر من صفر" }

        val customer = customerDao.getCustomer(customerId)
            ?: error("العميل غير موجود")

        require(!customer.isArchived) { "العميل مؤرشف" }

        val balance = customerDao.getCustomerBalance(customerId)
        require(balance > 0) { "لا يوجد مبلغ متبقٍ على هذا العميل" }
        require(amount <= balance) {
            "قيمة الدفعة أكبر من المبلغ المتبقي على العميل"
        }

        return customerDao.insertPayment(
            CustomerPaymentEntity(
                customerId = customerId,
                amount = amount,
                note = note.trim()
            )
        )
    }
}